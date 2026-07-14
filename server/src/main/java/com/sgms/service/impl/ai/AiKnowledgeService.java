package com.sgms.service.impl.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgms.mapper.AiKnowledgeMapper;
import com.sgms.pojo.AiKnowledge;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AiKnowledgeService {
    private static final int RAG_TOP_K = 3;
    private static final int RAG_MAX_CHUNK_LENGTH = 1200;

    @Autowired
    private AiKnowledgeMapper aiKnowledgeMapper;

    public int getDefaultTopK() {
        return RAG_TOP_K;
    }

    public void seedKnowledgeIfEmpty() {
    }

    public void clearKnowledge() {
        aiKnowledgeMapper.delete(new LambdaQueryWrapper<>());
    }

    public int seedDefaultKnowledge(Integer count) {
        int target = count == null ? 120 : Math.max(count, 100);
        List<AiKnowledge> items = buildDefaultKnowledge();
        if (items.size() > target) {
            items = new ArrayList<>(items.subList(0, target));
        }
        while (items.size() < target) {
            int idx = items.size() + 1;
            addEntry(items, "系统补充条目 " + idx, "system", "补充条目 " + idx + "：用于扩展知识库容量，建议后续用真实业务内容替换。");
        }
        for (AiKnowledge item : items) {
            aiKnowledgeMapper.insert(item);
        }
        return items.size();
    }

    public String buildRagContext(String question) {
        if (question == null || question.isBlank()) {
            return "";
        }
        List<AiKnowledge> docs = searchKnowledge(question, RAG_TOP_K);
        if (docs.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int idx = 1;
        for (AiKnowledge doc : docs) {
            String content = doc.getContent();
            if (content != null && content.length() > RAG_MAX_CHUNK_LENGTH) {
                content = content.substring(0, RAG_MAX_CHUNK_LENGTH);
            }
            sb.append("资料").append(idx).append(" 标题: ").append(doc.getTitle() == null ? "" : doc.getTitle()).append("\n");
            sb.append("来源: ").append(doc.getSource() == null ? "" : doc.getSource()).append("\n");
            sb.append("内容: ").append(content == null ? "" : content).append("\n");
            idx++;
        }
        return sb.toString().trim();
    }

    public List<AiKnowledge> searchKnowledge(String query, Integer topK) {
        int limit = topK == null || topK <= 0 ? RAG_TOP_K : topK;
        if (query == null || query.isBlank()) {
            return List.of();
        }
        List<AiKnowledge> all = aiKnowledgeMapper.selectList(new LambdaQueryWrapper<AiKnowledge>().orderByDesc(AiKnowledge::getId));
        if (all.isEmpty()) {
            return List.of();
        }
        List<String> keywords = extractKeywords(query);
        return all.stream()
            .map(doc -> Map.entry(doc, scoreDocument(doc, keywords)))
            .filter(entry -> entry.getValue() > 0)
            .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
            .limit(limit)
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }

    private int scoreDocument(AiKnowledge doc, List<String> keywords) {
        if (doc == null) {
            return 0;
        }
        String content = doc.getContent();
        String title = doc.getTitle();
        if ((content == null || content.isBlank()) && (title == null || title.isBlank())) {
            return 0;
        }
        String lowerContent = content == null ? "" : content.toLowerCase();
        String lowerTitle = title == null ? "" : title.toLowerCase();
        int score = 0;
        for (String keyword : keywords) {
            if (keyword.isBlank()) continue;
            String key = keyword.toLowerCase();
            int idx = lowerContent.indexOf(key);
            while (idx >= 0) {
                score++;
                idx = lowerContent.indexOf(key, idx + key.length());
            }
            int titleIdx = lowerTitle.indexOf(key);
            while (titleIdx >= 0) {
                score += 3;
                titleIdx = lowerTitle.indexOf(key, titleIdx + key.length());
            }
        }
        return score;
    }

    private List<String> extractKeywords(String query) {
        String cleaned = query.replaceAll("[\\p{Punct}，。！？、；：“”‘’（）【】]", " ");
        String[] parts = cleaned.split("\\s+");
        List<String> keywords = new ArrayList<>();
        for (String part : parts) {
            if (part.length() >= 2) {
                keywords.add(part);
            }
        }
        if (query.length() >= 2) {
            keywords.add(query);
        }
        return keywords.stream().distinct().limit(10).collect(Collectors.toList());
    }

    private List<AiKnowledge> buildDefaultKnowledge() {
        List<AiKnowledge> items = new ArrayList<>();

        String[] regulationTitles = {
            "补考与重修规定", "成绩评定标准", "奖学金评定办法", "考勤处罚规定", "学业预警流程",
            "缓考申请流程", "课程退选规则", "成绩复核流程", "学籍异动说明", "实验室安全守则",
            "教学周安排说明", "课堂纪律要求", "作业与诚信规范", "课堂出勤判定规则", "补录成绩流程",
            "课程成绩认定", "优秀学生评定", "课程免修条件", "实践课程要求", "毕业资格审核"
        };
        String[] regulationContents = {
            "不及格课程需在下一学期申请补考，补考仍不及格则进入重修流程，申请时间以教务通知为准。",
            "成绩由平时成绩与期末成绩构成，比例根据课程性质确定，常见比例为4:6或3:7。",
            "奖学金评定以GPA为核心，同时参考科研、竞赛、志愿服务等综合加分项。",
            "累计缺勤达到课程总学时的三分之一，将取消该课程考试资格。",
            "连续两学期不及格门数超标触发学业预警，需提交学习计划并进行辅导。",
            "因病或重大事务可申请缓考，需提交证明材料并在规定时间内完成申请。",
            "课程退选需在选课窗口期内完成，逾期不受理。",
            "成绩发布后7天内可申请复核，复核仅核对加总与登分，不重新阅卷。",
            "转专业、休学、复学等学籍变更需通过学院审批并备案教务处。",
            "进入实验室需遵守安全规范，违规操作将暂停实验资格并通报处理。",
            "教学周安排以校历为准，节假日调课需提前一周公告。",
            "课堂内禁止干扰教学秩序的行为，教师可对违规行为进行记录。",
            "作业须独立完成，抄袭或代写将按学术不端处理。",
            "签到与课堂点名均可作为出勤依据，迟到超过15分钟按缺勤计。",
            "补录成绩需提供原始评分依据并经课程负责人签字确认。",
            "课程成绩由任课教师认定，教务处进行抽查与归档。",
            "优秀学生评定综合成绩排名、德育记录与社会实践表现。",
            "免修需提供相关证书或成绩证明，经学院审核通过后备案。",
            "实践课程须完成指定项目与报告，不得以理论成绩替代。",
            "毕业资格审核包含学分、必修课、实践环节与学籍状态。"
        };
        for (int i = 0; i < regulationTitles.length; i++) {
            addEntry(items, regulationTitles[i], "regulations", regulationContents[i]);
        }

        String[] courses = {
            "Java程序设计", "数据结构", "计算机网络", "数据库原理", "操作系统",
            "软件工程", "离散数学", "Python编程", "Web开发", "人工智能导论"
        };
        String[] courseIntro = {
            "覆盖面向对象、集合框架、多线程与网络编程等核心能力。",
            "讲解线性表、树、图与常见算法，为高级开发奠定基础。",
            "涵盖OSI/TCP/IP模型、路由与传输机制、网络安全基础。",
            "聚焦关系模型、SQL、事务与索引优化。",
            "介绍进程线程、内存管理、文件系统与系统调度。",
            "强调需求分析、架构设计、测试与项目管理实践。",
            "以集合、关系与逻辑为核心训练抽象思维。",
            "覆盖语法基础、数据处理与自动化脚本实践。",
            "讲解HTML/CSS/JS与前后端协作基础。",
            "介绍机器学习基础概念、应用场景与伦理问题。"
        };
        String[] courseGoals = {
            "掌握Java核心语法并能独立完成中型项目开发。",
            "能够选择合适的数据结构与算法解决问题。",
            "理解网络协议并能进行基础网络排障。",
            "能够设计规范的数据库结构并编写高效查询。",
            "理解操作系统关键机制并分析性能瓶颈。",
            "具备规范的软件工程流程与团队协作能力。",
            "掌握形式化描述与逻辑推理能力。",
            "能够使用Python完成数据分析与自动化任务。",
            "具备构建前端页面与基础交互的能力。",
            "形成AI基础认知并具备应用落地意识。"
        };
        String[] coursePrereq = {
            "建议先修C语言或任意一门程序设计基础课程。",
            "建议先修C语言与离散数学。",
            "建议先修计算机组成原理与数据通信基础。",
            "建议先修数据结构与计算机组成原理。",
            "建议先修计算机组成原理。",
            "建议先修面向对象程序设计。",
            "建议先修高等数学与程序设计基础。",
            "建议具备基础编程与算法思维。",
            "建议先修程序设计基础与数据库基础。",
            "建议具备编程基础与概率统计基础。"
        };
        String[] courseBooks = {
            "《Java核心技术》与官方Java文档。",
            "《数据结构与算法分析》及配套习题。",
            "《计算机网络：自顶向下方法》。",
            "《数据库系统概念》与MySQL官方文档。",
            "《现代操作系统》与实验指导书。",
            "《软件工程导论》与敏捷实践资料。",
            "《离散数学及其应用》。",
            "《Python编程：从入门到实践》。",
            "《JavaScript高级程序设计》与MDN。",
            "《人工智能：一种现代方法》导读章节。"
        };
        String[] courseAssess = {
            "平时作业40%，期末考试60%。",
            "实验与作业50%，期末考试50%。",
            "实验报告30%，期末考试70%。",
            "项目报告40%，期末考试60%。",
            "平时作业30%，期末考试70%。",
            "项目实践60%，期末报告40%。",
            "作业与测验50%，期末考试50%。",
            "项目实践50%，期末考试50%。",
            "课堂项目40%，期末考试60%。",
            "案例报告40%，期末考试60%。"
        };
        for (int i = 0; i < courses.length; i++) {
            addEntry(items, courses[i] + " - 课程简介", "syllabi", courseIntro[i]);
            addEntry(items, courses[i] + " - 教学目标", "syllabi", courseGoals[i]);
            addEntry(items, courses[i] + " - 先修要求", "syllabi", coursePrereq[i]);
            addEntry(items, courses[i] + " - 参考教材", "syllabi", courseBooks[i]);
            addEntry(items, courses[i] + " - 考核方式", "syllabi", courseAssess[i]);
        }

        String[] serviceTitles = {
            "教务处职责范围", "学生处服务事项", "辅导员办公时间", "成绩证明开具流程", "在校证明办理流程",
            "缓考申请办理流程", "学籍证明办理流程", "考试安排查询方式", "课程表调整申请", "实习备案流程",
            "宿舍调换申请", "校园卡补办流程", "心理咨询预约", "图书馆借阅规则", "实验室开放时间"
        };
        String[] serviceContents = {
            "教务处负责课程安排、成绩管理与教学质量监督。",
            "学生处负责奖助学金、学籍管理与学生事务协调。",
            "辅导员每周固定接待时间，具体安排以学院通知为准。",
            "成绩证明需在线申请并在教务处领取，处理周期为3个工作日。",
            "在校证明在线提交申请，审核通过后可自助打印。",
            "缓考申请需提交材料至学院审核后报教务处备案。",
            "学籍证明可在线申请并在指定地点领取。",
            "考试安排可在教务系统查询，临时调整会短信通知。",
            "课程表调整需填写申请表并获得学院审批。",
            "实习备案需提交企业信息与指导老师确认。",
            "宿舍调换需经宿管与学院双重审批。",
            "校园卡补办需前往一卡通中心办理并缴纳工本费。",
            "心理咨询需通过预约系统选择时段与咨询师。",
            "图书借阅规则包括借阅期限与逾期处理办法。",
            "实验室开放时间以课程安排与实验室公告为准。"
        };
        for (int i = 0; i < serviceTitles.length; i++) {
            addEntry(items, serviceTitles[i], "campus-services", serviceContents[i]);
        }

        String[] faqTitles = {
            "如何修改密码", "如何导出成绩统计图表", "学生为什么看不到他人成绩", "管理员有哪些功能",
            "教师如何批量录入成绩", "成绩导出格式说明", "如何查看个人成绩单", "如何联系任课教师",
            "如何查看考勤记录", "如何补录成绩", "如何删除课程", "课程信息修改流程",
            "如何查询历史公告", "如何重置账号状态", "登录失败常见原因"
        };
        String[] faqContents = {
            "在个人中心点击修改密码，输入原密码与新密码保存即可。",
            "在成绩统计页面点击导出按钮即可生成Excel或图片。",
            "学生权限限制仅可查看本人信息，避免隐私泄露。",
            "管理员可以进行用户、课程、学生、成绩等全局管理。",
            "教师在成绩管理页选择课程与班级后可批量录入。",
            "导出文件为Excel格式，包含学号、姓名与成绩字段。",
            "学生登录后进入个人中心即可查看成绩单。",
            "课程详情页显示任课教师信息与联系方式。",
            "考勤管理模块可按姓名或班级查询记录。",
            "补录成绩需提供原始评分依据并经管理员审核。",
            "删除课程需管理员权限并确认无相关成绩记录。",
            "课程信息修改需管理员或教师权限确认。",
            "公告模块支持分页查询，可查看历史记录。",
            "重置账号需要管理员在用户管理中操作。",
            "登录失败多因密码错误、账号被禁用或网络异常。"
        };
        for (int i = 0; i < faqTitles.length; i++) {
            addEntry(items, faqTitles[i], "faq", faqContents[i]);
        }

        return items;
    }

    private void addEntry(List<AiKnowledge> items, String title, String source, String content) {
        AiKnowledge knowledge = new AiKnowledge();
        knowledge.setTitle(title);
        knowledge.setSource(source);
        knowledge.setContent(content);
        knowledge.setCreateTime(LocalDateTime.now());
        items.add(knowledge);
    }

    private void addKnowledgeFromFile(List<AiKnowledge> seeds, String relativePath, String title) {
        try {
            Path base = Paths.get(System.getProperty("user.dir"));
            Path path = base.resolve(relativePath).normalize();
            if (!Files.exists(path)) {
                return;
            }
            String content = Files.readString(path);
            List<String> chunks = splitText(content, 1200);
            for (String chunk : chunks) {
                AiKnowledge knowledge = new AiKnowledge();
                knowledge.setTitle(title);
                knowledge.setSource(path.toString());
                knowledge.setContent(chunk);
                knowledge.setCreateTime(LocalDateTime.now());
                seeds.add(knowledge);
            }
        } catch (Exception e) {
            System.err.println("AI Service: Failed to seed knowledge from " + relativePath);
        }
    }

    private List<String> splitText(String content, int maxLen) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        String normalized = content.replace("\r\n", "\n").replace("\r", "\n");
        String[] parts = normalized.split("\\n\\s*\\n");
        List<String> chunks = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > maxLen) {
                flushChunk(buffer, chunks);
                chunks.addAll(splitBySentence(trimmed, maxLen));
                continue;
            }
            if (buffer.length() + trimmed.length() + 1 > maxLen) {
                flushChunk(buffer, chunks);
            }
            if (buffer.length() > 0) {
                buffer.append("\n\n");
            }
            buffer.append(trimmed);
        }
        flushChunk(buffer, chunks);
        return chunks;
    }

    private void flushChunk(StringBuilder buffer, List<String> chunks) {
        if (buffer.length() > 0) {
            chunks.add(buffer.toString());
            buffer.setLength(0);
        }
    }

    private List<String> splitBySentence(String text, int maxLen) {
        List<String> chunks = new ArrayList<>();
        String[] sentences = text.split("(?<=[。！？.!?])");
        StringBuilder buffer = new StringBuilder();
        for (String sentence : sentences) {
            String trimmed = sentence.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > maxLen) {
                flushChunk(buffer, chunks);
                chunks.addAll(splitHard(trimmed, maxLen));
                continue;
            }
            if (buffer.length() + trimmed.length() + 1 > maxLen) {
                flushChunk(buffer, chunks);
            }
            if (buffer.length() > 0) {
                buffer.append(" ");
            }
            buffer.append(trimmed);
        }
        flushChunk(buffer, chunks);
        return chunks;
    }

    private List<String> splitHard(String text, int maxLen) {
        List<String> chunks = new ArrayList<>();
        int index = 0;
        while (index < text.length()) {
            int end = Math.min(text.length(), index + maxLen);
            chunks.add(text.substring(index, end));
            index = end;
        }
        return chunks;
    }
}
