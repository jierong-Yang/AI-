package com.sgms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sgms.common.Result;
import com.sgms.common.RoleEnum;
import com.sgms.mapper.CourseMapper;
import com.sgms.mapper.GradeMapper;
import com.sgms.pojo.Course;
import com.sgms.service.AnalyticsService;
import com.sgms.vo.GradeVo;
import com.sgms.utils.ThreadLocalUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    @Autowired
    private GradeMapper gradeMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Result getKpiOverview(Map<String, Object> claims) {
        String teacherName = null;
        List<Long> courseIds = null;

        if (claims != null && RoleEnum.TEACHER.name().equals(claims.get("role"))) {
            teacherName = String.valueOf(claims.get("name"));
            List<Course> courses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>().eq(Course::getTeacherName, teacherName));
            if (courses.isEmpty()) {
                return Result.success(Map.of("totalStudents", 0, "totalCourses", 0, "avgScore", 0, "passRate", 0));
            }
            courseIds = courses.stream().map(Course::getId).toList();
        }

        String cacheKey = "analytics:kpi:" + (teacherName != null ? teacherName : "admin");
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return Result.success(objectMapper.readValue(cached, Map.class));
            }
        } catch (Exception ignored) {}

        Map<String, Object> kpi = gradeMapper.selectKpiOverview(teacherName, courseIds);
        if (kpi == null) kpi = new HashMap<>();
        kpi.putIfAbsent("totalStudents", 0L);
        kpi.putIfAbsent("totalCourses", 0L);
        kpi.putIfAbsent("avgScore", 0d);
        kpi.putIfAbsent("passRate", 0d);

        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(kpi), 30, TimeUnit.MINUTES);
        } catch (Exception ignored) {}

        return Result.success(kpi);
    }

    @Override
    public Result getGradeDistribution(Long courseId, String className) {
        String cacheKey = "analytics:dist:" + (courseId != null ? courseId : "all") + ":" + (className != null ? className : "all");
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return Result.success(objectMapper.readValue(cached, Map.class));
            }
        } catch (Exception ignored) {}

        Map<String, Object> dist = gradeMapper.selectGradeDistribution(className, courseId);
        if (dist == null) dist = new HashMap<>();

        String[] segments = {"below60", "s60to69", "s70to79", "s80to89", "above90"};
        for (String seg : segments) {
            dist.putIfAbsent(seg, 0L);
        }

        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(dist), 2, TimeUnit.HOURS);
        } catch (Exception ignored) {}

        return Result.success(dist);
    }

    @Override
    public Result getGradeTrend(String className, Long courseId, Integer days) {
        String cacheKey = "analytics:trend:" + (className != null ? className : "all") + ":" + (courseId != null ? courseId : "all");
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return Result.success(objectMapper.readValue(cached, List.class));
            }
        } catch (Exception ignored) {}

        // Use existing method with LIMIT to avoid full-table scan
        int limit = 3000;
        List<GradeVo> grades;
        if (className != null && !className.isEmpty()) {
            grades = gradeMapper.selectRecentGradesByClass(className, limit);
        } else {
            grades = gradeMapper.selectGradeList(null, null, courseId, null, null);
            if (grades.size() > limit) {
                grades = grades.subList(0, limit);
            }
        }

        Map<LocalDate, List<Double>> byDate = new LinkedHashMap<>();
        for (GradeVo g : grades) {
            if (g.getExamDate() == null || g.getScore() == null) continue;
            byDate.computeIfAbsent(g.getExamDate(), k -> new ArrayList<>()).add(g.getScore().doubleValue());
        }

        List<Map<String, Object>> trend = new ArrayList<>();
        for (var entry : byDate.entrySet()) {
            List<Double> scores = entry.getValue();
            double avg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            long passCount = scores.stream().filter(s -> s >= 60).count();
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", entry.getKey().toString());
            point.put("avg", Math.round(avg * 100.0) / 100.0);
            point.put("count", scores.size());
            point.put("passRate", Math.round((double) passCount / scores.size() * 10000.0) / 100.0);
            trend.add(point);
        }
        trend.sort(Comparator.comparing(p -> p.get("date").toString()));

        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(trend), 2, TimeUnit.HOURS);
        } catch (Exception ignored) {}

        return Result.success(trend);
    }

    @Override
    public Result getRanking(Long courseId, String className, Integer topN) {
        if (courseId == null) return Result.error("请选择课程");
        int n = topN == null || topN <= 0 ? 20 : Math.min(topN, 100);
        List<GradeVo> list = gradeMapper.selectRankingByCourse(courseId, className, n);
        List<Map<String, Object>> ranking = list.stream().map(g -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("studentName", g.getStudentName());
            m.put("studentNo", g.getStudentNo());
            m.put("className", g.getClassName());
            m.put("score", g.getScore());
            m.put("examDate", g.getExamDate());
            return m;
        }).collect(Collectors.toList());
        return Result.success(ranking);
    }

    @Override
    public Result getCompare(String classNames, Long courseId) {
        if (!StringUtils.hasText(classNames) || courseId == null) return Result.error("请选择班级和课程");

        List<String> classes = Arrays.stream(classNames.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        String cacheKey = "analytics:compare:" + String.join("-", classes) + ":" + courseId;
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return Result.success(objectMapper.readValue(cached, List.class));
            }
        } catch (Exception ignored) {}

        List<Map<String, Object>> result = new ArrayList<>();
        for (String cls : classes) {
            List<GradeVo> grades = gradeMapper.selectGradeList(null, cls, courseId, null, null);
            if (grades.isEmpty()) continue;
            double avg = grades.stream().filter(g -> g.getScore() != null).mapToDouble(g -> g.getScore().doubleValue()).average().orElse(0);
            double max = grades.stream().filter(g -> g.getScore() != null).mapToDouble(g -> g.getScore().doubleValue()).max().orElse(0);
            long passCount = grades.stream().filter(g -> g.getScore() != null && g.getScore().doubleValue() >= 60).count();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("className", cls);
            item.put("avg", Math.round(avg * 100.0) / 100.0);
            item.put("max", max);
            item.put("count", grades.size());
            item.put("passRate", grades.isEmpty() ? 0 : Math.round((double) passCount / grades.size() * 10000.0) / 100.0);
            result.add(item);
        }

        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(result), 2, TimeUnit.HOURS);
        } catch (Exception ignored) {}

        return Result.success(result);
    }
}
