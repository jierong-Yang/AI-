#!/usr/bin/env python3
"""批量生成海量模拟数据 SQL"""
import random
import hashlib

random.seed(2024)

# BCrypt hash of '123456'
BCRYPT_HASH = '$2a$10$NfNgZN6KFSVTPvYgrdFoQul8tuV7WegIBRCd0tQ.0SFERUapjwlh2'

SURNAMES = ['赵','钱','孙','李','周','吴','郑','王','冯','陈','褚','卫','蒋','沈','韩','杨','朱','秦','许','何',
            '张','孔','曹','严','华','金','魏','陶','姜','戚','谢','邹','喻','柏','水','窦','章','苏','潘','葛']
GIVENS  = ['伟','芳','娜','敏','静','丽','强','洋','明','涛','军','勇','艳','磊','秀','超','飞','杰','斌','宇',
           '文','博','轩','豪','恒','志','鹏','睿','晨','楠','琪','萱','雨','雪','菲','琳','洋']

CLASSES = ['计算机1班','计算机2班','计算机3班','计算机4班','计算机5班',
           '软件工程1班','软件工程2班','软件工程3班','软件工程4班','软件工程5班']
TEACHERS = ['张教授','王老师','李博士','赵讲师','陈教授','刘老师','周博士','吴教授','郑老师','孙教授']

COURSES = [
    ('C1001','Java程序设计'),('C1002','数据结构'),('C1003','计算机网络'),('C1004','操作系统'),
    ('C1005','数据库原理'),('C1006','Web前端开发'),('C1007','软件工程'),('C1008','人工智能导论'),
    ('C1009','大数据技术'),('C1010','信息安全'),('C1011','Python数据分析'),('C1012','机器学习'),
    ('C1013','云计算技术'),('C1014','分布式系统'),('C1015','编译原理'),('C1016','数字图像处理'),
    ('C1017','嵌入式开发'),('C1018','自然语言处理'),('C1019','区块链技术'),('C1020','DevOps实践')
]

STUDENT_COUNT = 10000
POST_COUNT = 5000
LOG_COUNT = 20000
KNOWLEDGE_COUNT = 500

# ========== Generate ==========

def gen_name():
    return random.choice(SURNAMES) + random.choice(GIVENS)

def gen_phone():
    return f"1{random.randint(30,99)}{random.randint(10000000,99999999)}"

# Password is fixed bcrypt hash

out = []
out.append("SET FOREIGN_KEY_CHECKS = 0;")
out.append("")
out.append("-- ====== Clear existing (keep admin/teacher users) ======")
out.append("DELETE FROM grade;")
out.append("DELETE FROM post;")
out.append("DELETE FROM sys_log;")
out.append("DELETE FROM ai_knowledge;")
out.append("DELETE FROM ai_memory;")
out.append("DELETE FROM student;")
out.append("DELETE FROM course;")
out.append("DELETE FROM sys_user WHERE role = 'STUDENT' AND username NOT IN ('student');")
out.append("")

# ====== Courses ======
out.append("-- ====== Courses (20) ======")
for c in COURSES:
    t = random.choice(TEACHERS)
    out.append(f"INSERT INTO course (course_no, name, teacher_name) VALUES ('{c[0]}', '{c[1]}', '{t}');")
out.append("")

# ====== Students & Users (10,000) ======
out.append("-- ====== Students (10000) ======")
out.append("-- Using batch insert for performance")
batch_users = []
batch_students = []
for i in range(1, STUDENT_COUNT + 1):
    sno = f"S2024{i:05d}"
    name = gen_name()
    cls = CLASSES[(i - 1) % len(CLASSES)]
    gender = random.randint(1, 2)
    age = random.randint(18, 24)
    phone = gen_phone()
    uname = sno.lower()
    batch_users.append(f"('{uname}', '{BCRYPT_HASH}', 'STUDENT', '{name}')")
    batch_students.append(f"('{sno}', '{name}', {gender}, {age}, '{phone}', '{cls}', NULL)")

    if len(batch_users) >= 500:
        out.append(f"INSERT INTO sys_user (username, password, role, name) VALUES {','.join(batch_users)};")
        batch_users = []

    if len(batch_students) >= 500:
        out.append(f"INSERT INTO student (student_no, name, gender, age, phone, class_name, user_id) VALUES {','.join(batch_students)};")
        batch_students = []

if batch_users:
    out.append(f"INSERT INTO sys_user (username, password, role, name) VALUES {','.join(batch_users)};")
if batch_students:
    out.append(f"INSERT INTO student (student_no, name, gender, age, phone, class_name, user_id) VALUES {','.join(batch_students)};")

# Link student to user
out.append("")
out.append("-- Link students to sys_user")
out.append("UPDATE student s JOIN sys_user u ON LOWER(s.student_no) = u.username SET s.user_id = u.id WHERE s.user_id IS NULL;")
out.append("")

# ====== Grades (~200000) - direct batch insert ======
out.append("-- ====== Grades (~200000) ======")
out.append("SET FOREIGN_KEY_CHECKS = 0;")
exam_dates = ['2023-09-15','2023-12-20','2024-01-10','2024-03-22','2024-05-18','2024-06-25',
              '2024-09-12','2024-12-19','2025-01-08','2025-03-21','2025-05-17','2025-06-24']
# Generate all student IDs and course IDs
student_ids = list(range(1, STUDENT_COUNT + 1))
course_ids = list(range(1, len(COURSES) + 1))

batch_grades = []
batch_count = 0
for sid in student_ids:
    for cid in course_ids:
        if random.random() < 0.98:
            score = round(40 + random.random() * 60, 1)
            exam_date = random.choice(exam_dates)
            batch_grades.append(f"({sid}, {cid}, {score}, '{exam_date}')")
            if len(batch_grades) >= 1000:
                out.append(f"INSERT INTO grade (student_id, course_id, score, exam_date) VALUES {','.join(batch_grades)};")
                batch_count += len(batch_grades)
                batch_grades = []

if batch_grades:
    out.append(f"INSERT INTO grade (student_id, course_id, score, exam_date) VALUES {','.join(batch_grades)};")
    batch_count += len(batch_grades)

out.append("SET FOREIGN_KEY_CHECKS = 1;")
out.append(f"-- Inserted {batch_count} grade records")
out.append("")

# ====== Posts (5,000) ======
out.append("-- ====== Posts (5000) ======")
post_types = ['ANNOUNCEMENT', 'QA', 'DISCUSSION']
announcement_titles = [
    "关于期末考试安排的通知", "2024年春季学期开学通知", "关于课程调整的重要通知",
    "奖学金评定结果公示", "关于毕业论文提交的通知", "补考安排通知",
    "实验室开放时间调整", "课程退选通知", "关于学术诚信的重要提醒",
    "就业指导讲座通知", "体育比赛报名通知", "宿舍安全检查通知",
    "图书馆寒假开放安排", "四六级考试报名通知", "关于校园网络维护的通知",
    "心理健康讲座通知", "关于助学金申请的通知", "安全教育培训通知",
    "社团招新通知", "关于校庆活动的通知"
]
qa_titles = [
    "Java中HashMap的底层原理是什么？", "如何优化MySQL查询性能？",
    "Python和R语言哪个更适合数据分析？", "操作系统课程的重点是什么？",
    "数据结构中红黑树要怎么理解？", "前端框架React和Vue怎么选？",
    "计算机网络期末复习重点有哪些？", "Linux常用命令有哪些？",
    "如何准备软件工程师面试？", "人工智能入门应该学什么？",
    "编译原理是不是很难？", "数据库事务的隔离级别怎么理解？",
    "分布式系统CAP理论怎么理解？", "Docker和Kubernetes的区别？",
    "毕业论文选题有什么建议？"
]

for i in range(POST_COUNT):
    ptype = random.choice(post_types)
    if ptype == 'ANNOUNCEMENT':
        title = random.choice(announcement_titles)
        content = f"各位同学：\n{title}，请相互转告。详情请查看学校官网或联系辅导员。"
    elif ptype == 'QA':
        title = random.choice(qa_titles)
        content = f"关于「{title}」，有没有同学可以分享一下经验？谢谢！"
    else:
        title = f"讨论：{random.choice(['学习方法','实习经验','课程难度','考试技巧'])}分享"
        content = f"大家来聊聊{title}吧，我先分享一些心得..."

    author = random.choice(['张老师','王老师','李博士','管理员'] + [f"s2024{random.randint(1,STUDENT_COUNT):05d}"])
    out.append(f"INSERT INTO post (title, content, type, author_name, author_role, create_time) VALUES ('{title}', \"{content}\", '{ptype}', '{author}', '{random.choice(['ADMIN','TEACHER','STUDENT'])}', DATE_SUB(NOW(), INTERVAL {random.randint(1,365)} DAY));")

out.append("")

# ====== Sys_Log (20,000) ======
out.append("-- ====== Sys Logs (20000) ======")
operations = ['新增学生','修改学生','删除学生','新增课程','修改课程','删除课程',
              '录入成绩','修改成绩','删除成绩','用户登录','用户退出','导出数据',
              '导入数据','查询成绩','查询学生','修改密码','新增用户','删除用户',
              '发布公告','回复帖子','AI对话']
methods = ['GET','POST','PUT','DELETE']
users = ['admin'] + [f"s2024{random.randint(1,STUDENT_COUNT):05d}" for _ in range(100)]

batch_logs = []
for i in range(LOG_COUNT):
    op = random.choice(operations)
    mtd = random.choice(methods)
    usr = random.choice(users)
    tim = random.randint(1, 2000)
    dt = f"DATE_SUB(NOW(), INTERVAL {random.randint(1,180)} DAY)"
    params = f"'{{\"query\":\"{random.choice(['name','score','class'])}\"}}'"
    batch_logs.append(f"('{usr}', '{op}', '{mtd}', {params}, {tim}, '127.0.0.1', {dt})")

    if len(batch_logs) >= 500:
        out.append(f"INSERT INTO sys_log (username, operation, method, params, time, ip, create_time) VALUES {','.join(batch_logs)};")
        batch_logs = []

if batch_logs:
    out.append(f"INSERT INTO sys_log (username, operation, method, params, time, ip, create_time) VALUES {','.join(batch_logs)};")

out.append("")

# ====== AI Knowledge (500) ======
out.append("-- ====== AI Knowledge (500) ======")
knowledge_topics = [
    ("课程",['Java程序设计','数据结构','计算机网络','操作系统','数据库原理']),
    ("学习方法",['时间管理','笔记技巧','考试策略','项目实践','团队协作']),
    ("校园服务",['图书馆','食堂','宿舍','网络中心','教务处']),
    ("就业指导",['简历撰写','面试技巧','职业规划','实习经验','薪资谈判']),
]
knowledge_contents = [
    "本课程是计算机专业的核心基础课程，要求学生掌握基本概念和原理，能够独立完成课程设计。",
    "学习方法建议：课前预习，课中认真听讲，课后及时复习，多做练习题巩固知识点。",
    "该服务窗口位于行政楼二楼，办公时间为周一至周五上午8:30-11:30，下午2:00-5:00。",
    "建议通过实践项目来加深理解，可以参加相关的竞赛和科研项目来提升综合能力。",
    "本学期考核方式为：平时作业30%，期中考试30%，期末考试40%。",
    "推荐参考教材包括该领域经典著作和最新研究论文，图书馆均可借阅。",
    "校园网用户可以通过统一认证平台登录，查看个人课表、成绩和缴费信息。",
    "该岗位要求具备扎实的专业基础和良好的沟通能力，有相关实习经验者优先。"
]

for i in range(KNOWLEDGE_COUNT):
    topic_cat, topic_items = random.choice(knowledge_topics)
    topic = random.choice(topic_items)
    title = f"{topic} - {random.choice(['课程大纲','学习方法','参考资源','考核方式','常见问题'])}"
    source = random.choice(['regulations','syllabi','faq','campus-services'])
    content = random.choice(knowledge_contents)
    out.append(f"INSERT INTO ai_knowledge (title, source, content) VALUES ('{title}', '{source}', '{content}');")

out.append("")
out.append("SET FOREIGN_KEY_CHECKS = 1;")
out.append("")
out.append(f"-- Generated: {STUDENT_COUNT} students × {len(COURSES)} courses ≈ {STUDENT_COUNT * len(COURSES)} grades")
out.append(f"-- Posts: {POST_COUNT}, Logs: {LOG_COUNT}, Knowledge: {KNOWLEDGE_COUNT}")

# Write
content = '\n'.join(out)
with open('big_data_mock.sql', 'w', encoding='utf-8') as f:
    f.write(content)

print(f"Generated big_data_mock.sql")
print(f"  Students: {STUDENT_COUNT}")
print(f"  Courses: {len(COURSES)}")
print(f"  Grades: ~{STUDENT_COUNT * len(COURSES)}")
print(f"  Posts: {POST_COUNT}")
print(f"  Logs: {LOG_COUNT}")
print(f"  Knowledge: {KNOWLEDGE_COUNT}")
print(f"  File size: {len(content) / 1024 / 1024:.1f} MB")
