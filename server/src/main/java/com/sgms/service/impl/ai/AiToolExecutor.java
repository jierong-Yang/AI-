package com.sgms.service.impl.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.mapper.GradeMapper;
import com.sgms.mapper.StudentMapper;
import com.sgms.pojo.Course;
import com.sgms.pojo.Grade;
import com.sgms.pojo.Post;
import com.sgms.pojo.Student;
import com.sgms.pojo.SysLog;
import com.sgms.service.CourseService;
import com.sgms.service.GradeService;
import com.sgms.service.PostService;
import com.sgms.service.StudentService;
import com.sgms.service.SysLogService;
import com.sgms.service.UserService;
import com.sgms.utils.ThreadLocalUtil;
import com.sgms.vo.GradeVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class AiToolExecutor {
    @Autowired
    private GradeMapper gradeMapper;

    @Autowired
    private PostService postService;

    @Autowired
    private SysLogService sysLogService;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private GradeService gradeService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private CourseService courseService;

    @Autowired
    private UserService userService;

    @Autowired
    private AiKnowledgeService aiKnowledgeService;

    @Autowired
    private ObjectMapper objectMapper;

    public Object executeTool(String name, Map<String, Object> args, Map<String, Object> claims) {
        return switch (name) {
            case "get_class_recent_exams" -> getClassRecentExams(args, claims);
            case "get_grade_stats" -> getGradeStats(args, claims);
            case "get_announcements" -> getAnnouncements(args);
            case "write_sys_log" -> writeSysLog(args, claims);
            case "mcp_user_page" -> mcpUserPage(args);
            case "mcp_user_add" -> mcpUserAdd(args, claims);
            case "mcp_user_update" -> mcpUserUpdate(args, claims);
            case "mcp_user_delete" -> mcpUserDelete(args, claims);
            case "mcp_student_page" -> mcpStudentPage(args);
            case "mcp_student_add" -> mcpStudentAdd(args);
            case "mcp_student_update" -> mcpStudentUpdate(args);
            case "mcp_student_delete" -> mcpStudentDelete(args);
            case "mcp_student_classes" -> mcpStudentClasses();
            case "mcp_course_page" -> mcpCoursePage(args);
            case "mcp_course_add" -> mcpCourseAdd(args);
            case "mcp_course_update" -> mcpCourseUpdate(args);
            case "mcp_course_delete" -> mcpCourseDelete(args);
            case "mcp_course_list" -> mcpCourseList();
            case "mcp_grade_page" -> mcpGradePage(args);
            case "mcp_grade_add_batch" -> mcpGradeAddBatch(args);
            case "mcp_grade_update" -> mcpGradeUpdate(args);
            case "mcp_grade_delete" -> mcpGradeDelete(args);
            case "mcp_grade_my" -> mcpGradeMy(claims);
            case "mcp_grade_stats" -> mcpGradeStats(args);
            case "mcp_post_page" -> mcpPostPage(args);
            case "mcp_post_add" -> mcpPostAdd(args);
            case "mcp_post_reply" -> mcpPostReply(args);
            case "mcp_post_delete" -> mcpPostDelete(args);
            case "mcp_kb_search" -> mcpKnowledgeSearch(args);
            case "generate_student_report" -> generateStudentReport(args, claims);
            case "generate_class_report" -> generateClassReport(args, claims);
            case "generate_grade_alert" -> generateGradeAlert(args, claims);
            case "analyze_grade_trend" -> analyzeGradeTrend(args, claims);
            case "send_class_notification" -> sendClassNotification(args, claims);
            case "send_grade_notify" -> sendGradeNotify(args, claims);
            case "send_alert_notification" -> sendAlertNotification(args, claims);
            case "batch_enroll_courses" -> batchEnrollCourses(args, claims);
            case "batch_update_student_info" -> batchUpdateStudentInfo(args, claims);
            case "get_workflow_suggestions" -> getWorkflowSuggestions(args, claims);
            default -> Map.of("error", "未知工具");
        };
    }

    public Object normalizeToolResult(Object result) {
        if (result instanceof Result<?> res) {
            Map<String, Object> mapped = new HashMap<>();
            mapped.put("code", res.getCode());
            mapped.put("message", res.getMessage());
            mapped.put("data", res.getData());
            mapped.put("timestamp", res.getTimestamp());
            return mapped;
        }
        return result;
    }

    public Object getAnnouncements(Map<String, Object> args) {
        Integer limit = getIntArg(args, "limit", 5);
        Result res = postService.page(1, limit, "ANNOUNCEMENT", null);
        Object data = res.getData();
        List<Map<String, Object>> list = new ArrayList<>();
        if (data instanceof PageInfo<?> pageInfo) {
            List<?> rawList = pageInfo.getList();
            for (Object item : rawList) {
                if (item instanceof Post post) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", post.getId());
                    row.put("title", post.getTitle());
                    row.put("content", post.getContent());
                    row.put("authorName", post.getAuthorName());
                    row.put("createTime", post.getCreateTime());
                    list.add(row);
                }
            }
        }
        return list;
    }

    private Object getClassRecentExams(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        Integer limit = getIntArg(args, "limit", 3);
        className = resolveClassName(className, claims);
        if (className == null || className.isBlank()) {
            return Map.of("error", "班级不能为空");
        }
        int fetchLimit = Math.max(200, limit * 100);
        List<GradeVo> list = gradeMapper.selectRecentGradesByClass(className, fetchLimit);
        List<GradeVo> sorted = list.stream()
            .filter(item -> item.getExamDate() != null)
            .sorted(Comparator.comparing(GradeVo::getExamDate, Comparator.reverseOrder()))
            .toList();

        Map<LocalDate, List<GradeVo>> grouped = new LinkedHashMap<>();
        for (GradeVo item : sorted) {
            LocalDate date = item.getExamDate();
            if (!grouped.containsKey(date) && grouped.size() >= limit) {
                break;
            }
            grouped.computeIfAbsent(date, k -> new ArrayList<>()).add(item);
        }

        List<Map<String, Object>> exams = new ArrayList<>();
        for (Map.Entry<LocalDate, List<GradeVo>> entry : grouped.entrySet()) {
            List<GradeVo> grades = entry.getValue();
            double sum = 0;
            double max = -1;
            double min = 101;
            int count = 0;
            Map<String, List<Double>> byCourse = new LinkedHashMap<>();
            for (GradeVo grade : grades) {
                if (grade.getScore() == null) continue;
                double score = grade.getScore().doubleValue();
                sum += score;
                max = Math.max(max, score);
                min = Math.min(min, score);
                count++;
                String courseName = grade.getCourseName();
                if (courseName != null) {
                    byCourse.computeIfAbsent(courseName, k -> new ArrayList<>()).add(score);
                }
            }
            List<Map<String, Object>> courseStats = new ArrayList<>();
            for (Map.Entry<String, List<Double>> courseEntry : byCourse.entrySet()) {
                List<Double> scores = courseEntry.getValue();
                double courseSum = scores.stream().filter(Objects::nonNull).mapToDouble(Double::doubleValue).sum();
                double courseAvg = scores.isEmpty() ? 0 : courseSum / scores.size();
                Map<String, Object> courseItem = new HashMap<>();
                courseItem.put("courseName", courseEntry.getKey());
                courseItem.put("avg", round(courseAvg));
                courseItem.put("count", scores.size());
                courseStats.add(courseItem);
            }
            Map<String, Object> item = new HashMap<>();
            item.put("examDate", entry.getKey());
            item.put("avg", count == 0 ? 0 : round(sum / count));
            item.put("max", count == 0 ? 0 : round(max));
            item.put("min", count == 0 ? 0 : round(min));
            item.put("count", count);
            item.put("courses", courseStats);
            exams.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("className", className);
        result.put("exams", exams);
        return result;
    }

    private Object getGradeStats(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        if (className != null && !className.isBlank()) {
            className = resolveClassName(className, claims);
        }
        Long courseId = getLongArg(args, "courseId");
        Result res = gradeService.getStats(className, courseId);
        return res.getData();
    }

    private Object writeSysLog(Map<String, Object> args, Map<String, Object> claims) {
        String operation = getStringArg(args, "operation");
        String params = getStringArg(args, "params");
        SysLog log = new SysLog();
        log.setCreateTime(LocalDateTime.now());
        log.setOperation(operation == null || operation.isBlank() ? "MCP" : operation);
        log.setMethod("MCP_TOOL");
        log.setParams(params);
        log.setTime(0L);
        log.setIp("mcp");
        if (claims != null) {
            Object username = claims.get("username");
            if (username != null) {
                log.setUsername(username.toString());
            }
        }
        sysLogService.save(log);
        return Map.of("saved", true);
    }

    private Object mcpUserPage(Map<String, Object> args) {
        requireAdmin((Map<String, Object>) ThreadLocalUtil.get());
        Integer page = getIntArg(args, "page", 1);
        Integer pageSize = getIntArg(args, "pageSize", 10);
        String name = getStringArg(args, "name");
        return userService.page(page, pageSize, name);
    }

    private Object mcpUserAdd(Map<String, Object> args, Map<String, Object> claims) {
        requireAdmin(claims);
        com.sgms.pojo.SysUser user = mapArgs(args, com.sgms.pojo.SysUser.class);
        if (user == null || isBlank(user.getUsername()) || isBlank(user.getPassword()) || isBlank(user.getRole()) || isBlank(user.getName())) {
            return Result.error("username,password,role,name不能为空");
        }
        return userService.add(user);
    }

    private Object mcpUserUpdate(Map<String, Object> args, Map<String, Object> claims) {
        requireAdmin(claims);
        com.sgms.pojo.SysUser user = mapArgs(args, com.sgms.pojo.SysUser.class);
        if (user == null || user.getId() == null || isBlank(user.getRole())) {
            return Result.error("id和role不能为空");
        }
        return userService.update(user);
    }

    private Object mcpUserDelete(Map<String, Object> args, Map<String, Object> claims) {
        requireAdmin(claims);
        Long id = getLongArg(args, "id");
        if (id == null) {
            return Result.error("id不能为空");
        }
        return userService.delete(id);
    }

    private Object mcpStudentPage(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        Integer page = getIntArg(args, "page", 1);
        Integer pageSize = getIntArg(args, "pageSize", 10);
        String name = getStringArg(args, "name");
        String studentNo = getStringArg(args, "studentNo");
        String className = getStringArg(args, "className");
        return studentService.page(page, pageSize, name, studentNo, className);
    }

    private Object mcpStudentAdd(Map<String, Object> args) {
        requireAdmin((Map<String, Object>) ThreadLocalUtil.get());
        com.sgms.pojo.Student student = mapArgs(args, com.sgms.pojo.Student.class);
        if (student == null) {
            return Result.error("参数不能为空");
        }
        return studentService.add(student);
    }

    private Object mcpStudentUpdate(Map<String, Object> args) {
        requireAdmin((Map<String, Object>) ThreadLocalUtil.get());
        com.sgms.pojo.Student student = mapArgs(args, com.sgms.pojo.Student.class);
        if (student == null || student.getId() == null) {
            return Result.error("id不能为空");
        }
        return studentService.updateStudent(student);
    }

    private Object mcpStudentDelete(Map<String, Object> args) {
        requireAdmin((Map<String, Object>) ThreadLocalUtil.get());
        List<Long> ids = getLongListArg(args, "ids");
        if (ids == null || ids.isEmpty()) {
            return Result.error("ids不能为空");
        }
        return studentService.deleteBatch(ids);
    }

    private Object mcpStudentClasses() {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        return Result.success(studentService.getClasses());
    }

    private Object mcpCoursePage(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        Integer page = getIntArg(args, "page", 1);
        Integer pageSize = getIntArg(args, "pageSize", 10);
        String name = getStringArg(args, "name");
        return courseService.page(page, pageSize, name);
    }

    private Object mcpCourseAdd(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        com.sgms.pojo.Course course = mapArgs(args, com.sgms.pojo.Course.class);
        if (course == null) {
            return Result.error("参数不能为空");
        }
        return courseService.add(course);
    }

    private Object mcpCourseUpdate(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        com.sgms.pojo.Course course = mapArgs(args, com.sgms.pojo.Course.class);
        if (course == null || course.getId() == null) {
            return Result.error("id不能为空");
        }
        return courseService.updateCourse(course);
    }

    private Object mcpCourseDelete(Map<String, Object> args) {
        requireAdmin((Map<String, Object>) ThreadLocalUtil.get());
        List<Long> ids = getLongListArg(args, "ids");
        if (ids == null || ids.isEmpty()) {
            return Result.error("ids不能为空");
        }
        return courseService.deleteBatch(ids);
    }

    private Object mcpCourseList() {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        return Result.success(courseService.list());
    }

    private Object mcpGradePage(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        Integer page = getIntArg(args, "page", 1);
        Integer pageSize = getIntArg(args, "pageSize", 10);
        String studentName = getStringArg(args, "studentName");
        String className = getStringArg(args, "className");
        Long courseId = getLongArg(args, "courseId");
        if (className != null && !className.isBlank() && pageSize < 50) {
            pageSize = 200;
        }
        return gradeService.page(page, pageSize, studentName, className, courseId);
    }

    private Object mcpGradeAddBatch(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        Object raw = args == null ? null : args.get("grades");
        List<com.sgms.pojo.Grade> grades = mapList(raw, com.sgms.pojo.Grade.class);
        if (grades == null || grades.isEmpty()) {
            return Result.error("grades不能为空");
        }
        return gradeService.addBatch(grades);
    }

    private Object mcpGradeUpdate(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        Grade grade = mapArgs(args, Grade.class);
        if (grade == null) {
            grade = new Grade();
        }
        Long studentId = resolveStudentIdFromArgs(args, grade);
        if (studentId != null) {
            grade.setStudentId(studentId);
        }
        Long courseId = resolveCourseIdFromArgs(args, grade);
        if (courseId != null) {
            grade.setCourseId(courseId);
        }
        if (grade.getId() == null) {
            if (grade.getStudentId() == null || grade.getCourseId() == null) {
                return Result.error("studentId/courseId或学生学号/课程名称不能为空");
            }
            Long gradeId = findGradeId(grade.getStudentId(), grade.getCourseId());
            if (gradeId == null) {
                return Result.error("未找到对应成绩记录");
            }
            grade.setId(gradeId);
        }
        return gradeService.updateGrade(grade);
    }

    private Object mcpGradeDelete(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        List<Long> ids = getLongListArg(args, "ids");
        if (ids == null || ids.isEmpty()) {
            return Result.error("ids不能为空");
        }
        gradeService.removeByIds(ids);
        return Result.success();
    }

    private Object mcpGradeMy(Map<String, Object> claims) {
        Long userId = claims != null && claims.get("id") != null ? Long.valueOf(claims.get("id").toString()) : null;
        if (userId == null) {
            return Result.error("用户信息缺失");
        }
        return gradeService.getMyGrades(userId);
    }

    private Object mcpGradeStats(Map<String, Object> args) {
        requireNotStudent((Map<String, Object>) ThreadLocalUtil.get());
        String className = getStringArg(args, "className");
        Long courseId = getLongArg(args, "courseId");
        return gradeService.getStats(className, courseId);
    }

    private Object mcpPostPage(Map<String, Object> args) {
        Integer page = getIntArg(args, "page", 1);
        Integer pageSize = getIntArg(args, "pageSize", 10);
        String type = getStringArg(args, "type");
        Long replyTo = getLongArg(args, "replyTo");
        return postService.page(page, pageSize, type, replyTo);
    }

    private Object mcpPostAdd(Map<String, Object> args) {
        com.sgms.pojo.Post post = mapArgs(args, com.sgms.pojo.Post.class);
        if (post == null || isBlank(post.getTitle()) || isBlank(post.getContent())) {
            return Result.error("标题和内容不能为空");
        }
        return postService.add(post);
    }

    private Object mcpPostReply(Map<String, Object> args) {
        com.sgms.pojo.Post post = mapArgs(args, com.sgms.pojo.Post.class);
        if (post == null || post.getReplyTo() == null || isBlank(post.getContent())) {
            return Result.error("replyTo和内容不能为空");
        }
        return postService.reply(post);
    }

    private Object mcpPostDelete(Map<String, Object> args) {
        Long id = getLongArg(args, "id");
        if (id == null) {
            return Result.error("id不能为空");
        }
        return postService.delete(id);
    }

    private Object mcpKnowledgeSearch(Map<String, Object> args) {
        String query = getStringArg(args, "query");
        Integer topK = getIntArg(args, "topK", aiKnowledgeService.getDefaultTopK());
        return aiKnowledgeService.searchKnowledge(query, topK);
    }

    // ====== 智能报告工具 ======

    private Object generateStudentReport(Map<String, Object> args, Map<String, Object> claims) {
        String studentName = getStringArg(args, "studentName");
        String studentNo = getStringArg(args, "studentNo");
        requireNotStudent(claims);

        com.sgms.pojo.Student student = null;
        if (!isBlank(studentNo)) {
            student = studentMapper.selectOne(new LambdaQueryWrapper<com.sgms.pojo.Student>()
                .eq(com.sgms.pojo.Student::getStudentNo, studentNo));
        }
        if (student == null && !isBlank(studentName)) {
            student = studentMapper.selectOne(new LambdaQueryWrapper<com.sgms.pojo.Student>()
                .eq(com.sgms.pojo.Student::getName, studentName).last("limit 1"));
        }
        if (student == null) {
            return Map.of("error", "未找到学生，请提供正确的姓名或学号");
        }

        List<GradeVo> grades = gradeMapper.selectGradeList(null, null, null, student.getId(), null);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("studentName", student.getName());
        report.put("studentNo", student.getStudentNo());
        report.put("className", student.getClassName());
        report.put("totalCourses", grades.size());

        if (!grades.isEmpty()) {
            double totalScore = 0;
            double maxScore = 0;
            double minScore = 100;
            Map<String, Object> bestCourse = null;
            Map<String, Object> worstCourse = null;
            int passCount = 0;
            List<Map<String, Object>> courseDetails = new ArrayList<>();

            for (GradeVo g : grades) {
                double s = g.getScore() == null ? 0 : g.getScore().doubleValue();
                totalScore += s;
                if (s > maxScore) maxScore = s;
                if (s < minScore) minScore = s;
                if (s >= 60) passCount++;

                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put("courseName", g.getCourseName());
                detail.put("score", s);
                detail.put("examDate", g.getExamDate());
                detail.put("passed", s >= 60);
                courseDetails.add(detail);

                if (bestCourse == null || s > ((Number) bestCourse.get("score")).doubleValue()) {
                    bestCourse = new LinkedHashMap<>(detail);
                }
                if (worstCourse == null || s < ((Number) worstCourse.get("score")).doubleValue()) {
                    worstCourse = new LinkedHashMap<>(detail);
                }
            }

            report.put("avgScore", round(totalScore / grades.size()));
            report.put("maxScore", maxScore);
            report.put("minScore", minScore);
            report.put("passCount", passCount);
            report.put("failCount", grades.size() - passCount);
            report.put("passRate", round((double) passCount / grades.size() * 100) + "%");
            report.put("bestCourse", bestCourse);
            report.put("worstCourse", worstCourse);
            report.put("courseDetails", courseDetails);
        }
        return report;
    }

    private Object generateClassReport(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        className = resolveClassName(className, claims);
        requireNotStudent(claims);
        if (isBlank(className)) return Map.of("error", "班级不能为空");

        List<GradeVo> grades = gradeMapper.selectGradeList(null, className, null, null, null);
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("className", className);
        report.put("totalRecords", grades.size());

        if (grades.isEmpty()) return report;

        // Per-course stats
        Map<String, List<Double>> byCourse = new LinkedHashMap<>();
        for (GradeVo g : grades) {
            if (g.getScore() == null) continue;
            byCourse.computeIfAbsent(
                g.getCourseName() == null ? "未知" : g.getCourseName(),
                k -> new ArrayList<>()
            ).add(g.getScore().doubleValue());
        }

        List<Map<String, Object>> courseStats = new ArrayList<>();
        double overallTotal = 0;
        int overallCount = 0;
        for (var entry : byCourse.entrySet()) {
            List<Double> scores = entry.getValue();
            double sum = scores.stream().mapToDouble(Double::doubleValue).sum();
            double avg = sum / scores.size();
            double max = scores.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            double min = scores.stream().mapToDouble(Double::doubleValue).min().orElse(0);
            long passC = scores.stream().filter(s -> s >= 60).count();
            overallTotal += sum;
            overallCount += scores.size();

            Map<String, Object> cs = new LinkedHashMap<>();
            cs.put("courseName", entry.getKey());
            cs.put("avg", round(avg));
            cs.put("max", max);
            cs.put("min", min);
            cs.put("count", scores.size());
            cs.put("passCount", passC);
            cs.put("passRate", round((double) passC / scores.size() * 100) + "%");
            courseStats.add(cs);
        }

        report.put("overallAvg", overallCount > 0 ? round(overallTotal / overallCount) : 0);
        report.put("courseStats", courseStats);

        // Students needing attention (avg < 60)
        Map<String, List<Double>> byStudent = new LinkedHashMap<>();
        Map<String, String> studentNames = new LinkedHashMap<>();
        for (GradeVo g : grades) {
            if (g.getScore() == null) continue;
            String key = g.getStudentName() == null ? "未知" : g.getStudentName();
            studentNames.putIfAbsent(key, g.getStudentNo() == null ? "" : g.getStudentNo());
            byStudent.computeIfAbsent(key, k -> new ArrayList<>()).add(g.getScore().doubleValue());
        }
        List<Map<String, Object>> atRisk = new ArrayList<>();
        for (var entry : byStudent.entrySet()) {
            List<Double> scores = entry.getValue();
            double avg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            long fails = scores.stream().filter(s -> s < 60).count();
            if (avg < 60 || fails >= 2) {
                Map<String, Object> risk = new LinkedHashMap<>();
                risk.put("name", entry.getKey());
                risk.put("studentNo", studentNames.get(entry.getKey()));
                risk.put("avg", round(avg));
                risk.put("failCount", fails);
                risk.put("totalCourses", scores.size());
                atRisk.add(risk);
            }
        }
        report.put("atRiskStudents", atRisk);
        report.put("atRiskCount", atRisk.size());
        return report;
    }

    private Object generateGradeAlert(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        Long courseId = getLongArg(args, "courseId");
        double threshold = getIntArg(args, "threshold", 60);
        requireNotStudent(claims);
        if (!isBlank(className)) className = resolveClassName(className, claims);

        List<GradeVo> grades = gradeMapper.selectGradeList(null, className, courseId, null, null);
        if (grades.isEmpty()) return Map.of("message", "暂无不达标学生", "alerts", List.of());

        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (GradeVo g : grades) {
            if (g.getScore() == null || g.getScore().doubleValue() >= threshold) continue;
            String studentName = g.getStudentName() == null ? "未知" : g.getStudentName();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("courseName", g.getCourseName());
            item.put("score", g.getScore());
            item.put("examDate", g.getExamDate());
            item.put("studentNo", g.getStudentNo());
            item.put("className", g.getClassName());
            grouped.computeIfAbsent(studentName, k -> new ArrayList<>()).add(item);
        }

        List<Map<String, Object>> alerts = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            Map<String, Object> alert = new LinkedHashMap<>();
            alert.put("studentName", entry.getKey());
            alert.put("failCourses", entry.getValue().size());
            alert.put("details", entry.getValue());
            if (!entry.getValue().isEmpty()) {
                alert.put("className", ((Map) entry.getValue().get(0)).get("className"));
                alert.put("studentNo", ((Map) entry.getValue().get(0)).get("studentNo"));
            }
            alerts.add(alert);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("threshold", threshold);
        result.put("alertCount", alerts.size());
        result.put("alerts", alerts);
        return result;
    }

    private Object analyzeGradeTrend(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        Long courseId = getLongArg(args, "courseId");
        requireNotStudent(claims);
        if (!isBlank(className)) className = resolveClassName(className, claims);

        int fetchLimit = 500;
        List<GradeVo> grades;
        if (!isBlank(className)) {
            grades = gradeMapper.selectRecentGradesByClass(className, fetchLimit);
        } else {
            grades = gradeMapper.selectGradeList(null, null, courseId, null, null);
        }

        if (grades.isEmpty()) return Map.of("message", "无数据");

        // Group by exam date
        Map<String, List<Double>> byDate = new LinkedHashMap<>();
        for (GradeVo g : grades) {
            if (g.getExamDate() == null || g.getScore() == null) continue;
            String dateKey = g.getExamDate().toString();
            byDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(g.getScore().doubleValue());
        }

        List<Map<String, Object>> trend = new ArrayList<>();
        for (var entry : byDate.entrySet()) {
            List<Double> scores = entry.getValue();
            double avg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", entry.getKey());
            point.put("avg", round(avg));
            point.put("count", scores.size());
            trend.add(point);
        }

        // Sort by date
        trend.sort((a, b) -> String.valueOf(a.get("date")).compareTo(String.valueOf(b.get("date"))));

        // Trend direction
        String direction = "stable";
        if (trend.size() >= 2) {
            double first = ((Number) trend.get(0).get("avg")).doubleValue();
            double last = ((Number) trend.get(trend.size() - 1).get("avg")).doubleValue();
            direction = last > first + 2 ? "上升" : (last < first - 2 ? "下降" : "稳定");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("trendDirection", direction);
        result.put("examCount", trend.size());
        result.put("trendData", trend);
        return result;
    }

    // ====== 智能通知推送工具 ======

    private Object sendClassNotification(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        String title = getStringArg(args, "title");
        String content = getStringArg(args, "content");
        if (isBlank(className) || isBlank(title) || isBlank(content)) {
            return Map.of("error", "className, title, content 不能为空");
        }

        com.sgms.pojo.Post post = new com.sgms.pojo.Post();
        post.setTitle(title);
        post.setContent("【班级通知 - " + className + "】\n" + content);
        post.setType("ANNOUNCEMENT");
        Result res = postService.add(post);
        if (res.getCode() == 200) {
            return Map.of("success", true, "message", "通知已发布到班级: " + className);
        }
        return Map.of("success", false, "message", "发布失败: " + res.getMessage());
    }

    private Object sendGradeNotify(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        Long courseId = getLongArg(args, "courseId");
        requireNotStudent(claims);
        if (isBlank(className)) return Map.of("error", "班级不能为空");
        className = resolveClassName(className, claims);

        // Get grade stats
        Object stats = getGradeStats(Map.of("className", className, "courseId", courseId), claims);
        @SuppressWarnings("unchecked")
        Map<String, Object> statsMap = stats instanceof Map ? (Map<String, Object>) stats : new HashMap<>();

        String title = "成绩公布通知 - " + className;
        StringBuilder sb = new StringBuilder();
        sb.append(className).append("班成绩已公布，请同学们及时查看。\n");
        if (statsMap.containsKey("avg")) {
            sb.append("班级均分: ").append(statsMap.get("avg")).append("\n");
        }
        if (statsMap.containsKey("passRate")) {
            sb.append("及格率: ").append(statsMap.get("passRate")).append("\n");
        }
        sb.append("\n请登录系统查看详细成绩。");

        com.sgms.pojo.Post post = new com.sgms.pojo.Post();
        post.setTitle(title);
        post.setContent(sb.toString());
        post.setType("ANNOUNCEMENT");
        postService.add(post);
        return Map.of("success", true, "message", "成绩公布通知已发布");
    }

    private Object sendAlertNotification(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        double threshold = getIntArg(args, "threshold", 60);
        requireNotStudent(claims);
        if (isBlank(className)) return Map.of("error", "班级不能为空");
        className = resolveClassName(className, claims);

        Object alertResult = generateGradeAlert(
            Map.of("className", className, "threshold", threshold), claims);
        @SuppressWarnings("unchecked")
        Map<String, Object> alertMap = alertResult instanceof Map ? (Map<String, Object>) alertResult : new HashMap<>();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> alerts = (List<Map<String, Object>>) alertMap.getOrDefault("alerts", List.of());

        if (alerts.isEmpty()) {
            return Map.of("success", true, "message", "该班级无需要预警的学生");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("【学业预警】以下同学存在不及格科目，请及时关注：\n\n");
        for (Map<String, Object> alert : alerts) {
            Object name = alert.get("studentName");
            Object failCount = alert.get("failCourses");
            sb.append("- ").append(name).append(": ").append(failCount).append("门不及格\n");
        }
        sb.append("\n请相关同学尽快联系任课教师或辅导员。");

        com.sgms.pojo.Post post = new com.sgms.pojo.Post();
        post.setTitle("学业预警通知 - " + className);
        post.setContent(sb.toString());
        post.setType("ANNOUNCEMENT");
        postService.add(post);
        return Map.of("success", true, "message", "预警通知已发布，涉及 " + alerts.size() + " 名学生");
    }

    // ====== 批量自动化工具 ======

    private Object batchEnrollCourses(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        List<Long> courseIds = getLongListArg(args, "courseIds");
        requireNotStudent(claims);
        if (isBlank(className)) return Map.of("error", "班级不能为空");
        if (courseIds.isEmpty()) return Map.of("error", "课程ID列表不能为空");

        // Get all students in class
        List<com.sgms.pojo.Student> students = studentMapper.selectList(
            new LambdaQueryWrapper<com.sgms.pojo.Student>()
                .eq(com.sgms.pojo.Student::getClassName, className));
        if (students.isEmpty()) return Map.of("error", "该班级没有学生");

        List<Grade> newGrades = new ArrayList<>();
        for (var student : students) {
            for (Long courseId : courseIds) {
                // Check if grade already exists
                Grade existing = gradeMapper.selectOne(new LambdaQueryWrapper<Grade>()
                    .eq(Grade::getStudentId, student.getId())
                    .eq(Grade::getCourseId, courseId));
                if (existing != null) continue;

                Grade grade = new Grade();
                grade.setStudentId(student.getId());
                grade.setCourseId(courseId);
                grade.setExamDate(LocalDate.now());
                newGrades.add(grade);
            }
        }

        if (newGrades.isEmpty()) {
            return Map.of("success", true, "message", "所有学生已完成选课，无需操作", "count", 0);
        }
        gradeService.saveBatch(newGrades);

        return Map.of("success", true, "message", "成功为 " + students.size() + " 名学生录入 " + courseIds.size() + " 门课程", "count", newGrades.size());
    }

    private Object batchUpdateStudentInfo(Map<String, Object> args, Map<String, Object> claims) {
        String className = getStringArg(args, "className");
        String field = getStringArg(args, "field");
        String value = getStringArg(args, "value");
        requireAdmin(claims);
        if (isBlank(className) || isBlank(field) || isBlank(value)) {
            return Map.of("error", "className, field, value 不能为空");
        }

        List<com.sgms.pojo.Student> students = studentMapper.selectList(
            new LambdaQueryWrapper<com.sgms.pojo.Student>()
                .eq(com.sgms.pojo.Student::getClassName, className));
        if (students.isEmpty()) return Map.of("error", "该班级没有学生");

        int updated = 0;
        for (var student : students) {
            boolean changed = false;
            com.sgms.pojo.Student update = new com.sgms.pojo.Student();
            update.setId(student.getId());
            switch (field) {
                case "className" -> { update.setClassName(value); changed = true; }
                case "phone" -> { update.setPhone(value); changed = true; }
                default -> { return Map.of("error", "不支持的批量修改字段: " + field + "，支持: className, phone"); }
            }
            if (changed) {
                studentMapper.updateById(update);
                updated++;
            }
        }
        return Map.of("success", true, "message", "成功更新 " + updated + " 名学生", "field", field, "value", value);
    }

    // ====== 工作流建议 ======

    private Object getWorkflowSuggestions(Map<String, Object> args, Map<String, Object> claims) {
        String intent = getStringArg(args, "intent");
        String role = claims != null ? String.valueOf(claims.get("role")) : "STUDENT";

        Map<String, List<Map<String, String>>> workflows = new LinkedHashMap<>();
        workflows.put("成绩分析", List.of(
            Map.of("step", "1", "action", "选择班级", "tool", "mcp_student_classes"),
            Map.of("step", "2", "action", "查看成绩统计", "tool", "get_grade_stats"),
            Map.of("step", "3", "action", "分析考试趋势", "tool", "analyze_grade_trend"),
            Map.of("step", "4", "action", "生成班级报告", "tool", "generate_class_report")
        ));
        workflows.put("成绩录入", List.of(
            Map.of("step", "1", "action", "选择课程", "tool", "mcp_course_list"),
            Map.of("step", "2", "action", "查看班级学生", "tool", "mcp_student_page"),
            Map.of("step", "3", "action", "批量录入成绩", "tool", "mcp_grade_add_batch"),
            Map.of("step", "4", "action", "发布成绩通知", "tool", "send_grade_notify")
        ));
        workflows.put("预警管理", List.of(
            Map.of("step", "1", "action", "扫描预警学生", "tool", "generate_grade_alert"),
            Map.of("step", "2", "action", "生成学生报告", "tool", "generate_student_report"),
            Map.of("step", "3", "action", "发送预警通知", "tool", "send_alert_notification")
        ));
        workflows.put("学生管理", List.of(
            Map.of("step", "1", "action", "查看学生列表", "tool", "mcp_student_page"),
            Map.of("step", "2", "action", "批量添加学生", "tool", "batch_enroll_courses"),
            Map.of("step", "3", "action", "发布班级通知", "tool", "send_class_notification")
        ));

        List<Map<String, String>> matched = null;
        String matchedKey = null;
        for (var entry : workflows.entrySet()) {
            if (intent != null && entry.getKey().contains(intent)) {
                matched = entry.getValue();
                matchedKey = entry.getKey();
                break;
            }
        }
        if (matched == null && !workflows.isEmpty()) {
            var first = workflows.entrySet().iterator().next();
            matchedKey = first.getKey();
            matched = first.getValue();
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", role);
        result.put("availableWorkflows", new ArrayList<>(workflows.keySet()));
        if (matchedKey != null) {
            result.put("suggestedWorkflow", matchedKey);
            result.put("steps", matched);
        }
        return result;
    }

    private void requireAdmin(Map<String, Object> claims) {
        if (claims == null || !RoleEnum.ADMIN.name().equals(String.valueOf(claims.get("role")))) {
            throw new RuntimeException("无权操作");
        }
    }

    private void requireNotStudent(Map<String, Object> claims) {
        if (claims == null) {
            throw new RuntimeException("无权操作");
        }
        String role = String.valueOf(claims.get("role"));
        if (RoleEnum.STUDENT.name().equals(role)) {
            throw new RuntimeException("无权操作");
        }
    }

    private <T> T mapArgs(Map<String, Object> args, Class<T> clazz) {
        if (args == null) {
            return null;
        }
        return objectMapper.convertValue(args, clazz);
    }

    private <T> List<T> mapList(Object raw, Class<T> clazz) {
        if (raw == null) {
            return List.of();
        }
        List<T> list = new ArrayList<>();
        if (raw instanceof List<?> rawList) {
            for (Object item : rawList) {
                list.add(objectMapper.convertValue(item, clazz));
            }
        }
        return list;
    }

    private List<Long> getLongListArg(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value == null) return List.of();
        if (value instanceof List<?> list) {
            List<Long> ids = new ArrayList<>();
            for (Object item : list) {
                try {
                    ids.add(Long.valueOf(item.toString()));
                } catch (Exception ignored) {
                }
            }
            return ids;
        }
        try {
            return List.of(Long.valueOf(value.toString()));
        } catch (Exception e) {
            return List.of();
        }
    }

    private String resolveClassName(String className, Map<String, Object> claims) {
        if (claims == null) {
            return className;
        }
        String role = String.valueOf(claims.get("role"));
        if (RoleEnum.STUDENT.name().equals(role)) {
            Long userId = claims.get("id") == null ? null : Long.valueOf(claims.get("id").toString());
            if (userId == null) {
                throw new RuntimeException("用户信息缺失");
            }
            Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getUserId, userId));
            if (student == null) {
                throw new RuntimeException("未找到学生信息");
            }
            if (className != null && !className.isBlank() && !className.equals(student.getClassName())) {
                throw new RuntimeException("无权访问该班级");
            }
            return student.getClassName();
        }
        if (RoleEnum.TEACHER.name().equals(role)) {
            String teacherName = String.valueOf(claims.get("name"));
            List<String> allowed = gradeMapper.selectClassesByTeacher(teacherName);
            if (className == null || className.isBlank()) {
                if (allowed.size() == 1) {
                    return allowed.get(0);
                }
                throw new RuntimeException("请指定班级");
            }
            if (!allowed.contains(className)) {
                throw new RuntimeException("无权访问该班级");
            }
            return className;
        }
        return className;
    }

    private String getStringArg(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        return value == null ? null : value.toString();
    }

    private Integer getIntArg(Map<String, Object> args, String key, Integer defaultValue) {
        Object value = args == null ? null : args.get(key);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value.toString());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private Long getLongArg(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value == null) return null;
        try {
            return Long.parseLong(value.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private Long resolveStudentIdFromArgs(Map<String, Object> args, Grade grade) {
        if (grade != null && grade.getStudentId() != null) {
            return grade.getStudentId();
        }
        if (args == null) {
            return null;
        }
        Object rawStudentId = args.get("studentId");
        if (rawStudentId instanceof String rawStr) {
            String trimmed = rawStr.trim();
            if (!trimmed.isEmpty()) {
                if (trimmed.matches("\\d+")) {
                    Long idValue = Long.valueOf(trimmed);
                    Student byId = studentMapper.selectById(idValue);
                    if (byId != null) {
                        return byId.getId();
                    }
                    Student byNo = findStudentByStudentNo(trimmed);
                    if (byNo != null) {
                        return byNo.getId();
                    }
                    Student byNoWithPrefix = findStudentByStudentNo("S" + trimmed);
                    if (byNoWithPrefix != null) {
                        return byNoWithPrefix.getId();
                    }
                    return null;
                }
                Student byNo = findStudentByStudentNo(trimmed);
                if (byNo != null) {
                    return byNo.getId();
                }
                Student byNoWithPrefix = findStudentByStudentNo("S" + trimmed);
                if (byNoWithPrefix != null) {
                    return byNoWithPrefix.getId();
                }
            }
        } else if (rawStudentId != null) {
            try {
                Long idValue = Long.valueOf(rawStudentId.toString());
                Student byId = studentMapper.selectById(idValue);
                if (byId != null) {
                    return byId.getId();
                }
                Student byNo = findStudentByStudentNo(String.valueOf(rawStudentId));
                if (byNo != null) {
                    return byNo.getId();
                }
            } catch (Exception ignored) {
            }
        }
        String studentNo = getStringArg(args, "studentNo");
        if (!isBlank(studentNo)) {
            Student byNo = findStudentByStudentNo(studentNo);
            if (byNo != null) {
                return byNo.getId();
            }
            if (!studentNo.startsWith("S")) {
                Student byNoWithPrefix = findStudentByStudentNo("S" + studentNo);
                if (byNoWithPrefix != null) {
                    return byNoWithPrefix.getId();
                }
            }
        }
        String studentName = getStringArg(args, "studentName");
        String className = getStringArg(args, "className");
        if (!isBlank(studentName)) {
            LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .eq(Student::getName, studentName);
            if (!isBlank(className)) {
                wrapper.eq(Student::getClassName, className);
            }
            wrapper.last("limit 1");
            Student byName = studentMapper.selectOne(wrapper);
            if (byName != null) {
                return byName.getId();
            }
        }
        return null;
    }

    private Student findStudentByStudentNo(String studentNo) {
        if (isBlank(studentNo)) {
            return null;
        }
        return studentMapper.selectOne(new LambdaQueryWrapper<Student>()
            .eq(Student::getStudentNo, studentNo));
    }

    private Long resolveCourseIdFromArgs(Map<String, Object> args, Grade grade) {
        if (grade != null && grade.getCourseId() != null) {
            return grade.getCourseId();
        }
        if (args == null) {
            return null;
        }
        Long courseId = getLongArg(args, "courseId");
        if (courseId != null) {
            return courseId;
        }
        String courseName = getStringArg(args, "courseName");
        if (!isBlank(courseName)) {
            List<Course> courses = courseService.list(new LambdaQueryWrapper<Course>()
                .eq(Course::getName, courseName)
                .last("limit 1"));
            if (courses != null && !courses.isEmpty()) {
                return courses.get(0).getId();
            }
        }
        return null;
    }

    private Long findGradeId(Long studentId, Long courseId) {
        if (studentId == null || courseId == null) {
            return null;
        }
        Grade grade = gradeMapper.selectOne(new LambdaQueryWrapper<Grade>()
            .eq(Grade::getStudentId, studentId)
            .eq(Grade::getCourseId, courseId)
            .orderByDesc(Grade::getCreateTime)
            .last("limit 1"));
        return grade == null ? null : grade.getId();
    }
}
