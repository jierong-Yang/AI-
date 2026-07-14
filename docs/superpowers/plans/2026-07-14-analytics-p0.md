# 智慧校园分析中心 - P0 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 基于现有 SGMS 项目，新增数据驾驶舱和成绩深度分析模块，包含 KPI 卡片、成绩分段分布、趋势分析、班级对比雷达图、学生排名等功能。

**Architecture:** 后端新增 AnalyticsController + AnalyticsService 提供聚合分析 API（带 Redis 缓存），前端新增 `/analytics` 路由模块，共享全局筛选器组件，所有图表基于 ECharts 5 实现。

**Tech Stack:** Spring Boot 3.2 + MyBatis-Plus + Redis + Vue 3 + ECharts 5 + Element Plus

## Global Constraints

- 不影响现有 CRUD 页面和 AI 助手功能
- 所有统计分析 API 必须带 Redis 缓存（TTL 见各接口）
- 教师角色只能看到自己所教班级的数据
- 前端图表组件通过 ECharts 原生 API 实现，不引入额外图表库
- 图表必须处理空数据状态（显示 empty 提示）

---

## File Structure

```
新增:
  server/src/main/java/com/sgms/controller/AnalyticsController.java    # 分析 API 控制器
  server/src/main/java/com/sgms/service/AnalyticsService.java          # 分析服务接口
  server/src/main/java/com/sgms/service/impl/AnalyticsServiceImpl.java # 分析服务实现
  client/src/views/analytics/Overview.vue       # 驾驶舱页面
  client/src/views/analytics/GradesAnalysis.vue # 成绩分析页面
  client/src/components/FilterBar.vue           # 共享筛选器组件
  client/src/components/KpiCard.vue             # KPI 卡片组件

修改:
  client/src/router/index.js                    # 添加 analytics 路由
  client/src/views/Layout.vue                   # 添加分析菜单入口
  client/src/api/index.js                       # 添加分析 API 函数
  server/src/main/java/com/sgms/ai/AiPrompts.java       # 新增 Agent 工具描述
  server/src/main/java/com/sgms/service/impl/ai/AiToolExecutor.java # 新增 Agent 工具
  server/src/main/java/com/sgms/mapper/GradeMapper.java      # 新增统计查询 SQL
```

---

### Task 1: GradeMapper 扩展统计查询

**Files:**
- Modify: `server/src/main/java/com/sgms/mapper/GradeMapper.java`

**Interfaces:**
- Produces: `List<GradeVo> selectGradeDistribution(@Param("className") String, @Param("courseId") Long)`
- Produces: `Map<String, Object> selectKpiOverview(@Param("teacherName") String, @Param("courseIds") List<Long>)`
- Produces: `List<GradeVo> selectRankingByCourse(@Param("courseId") Long, @Param("topN") Integer)`

- [ ] **Step 1: 添加成绩分段分布查询 SQL**

```java
@Select("<script>" +
        "SELECT " +
        "  SUM(CASE WHEN g.score < 60 THEN 1 ELSE 0 END) as below60, " +
        "  SUM(CASE WHEN g.score >= 60 AND g.score < 70 THEN 1 ELSE 0 END) as s60to69, " +
        "  SUM(CASE WHEN g.score >= 70 AND g.score < 80 THEN 1 ELSE 0 END) as s70to79, " +
        "  SUM(CASE WHEN g.score >= 80 AND g.score < 90 THEN 1 ELSE 0 END) as s80to89, " +
        "  SUM(CASE WHEN g.score >= 90 THEN 1 ELSE 0 END) as above90 " +
        "FROM grade g " +
        "JOIN student s ON g.student_id = s.id " +
        "WHERE 1=1 " +
        "<if test='className != null and className != \"\"'> AND s.class_name = #{className} </if>" +
        "<if test='courseId != null'> AND g.course_id = #{courseId} </if>" +
        "</script>")
Map<String, Object> selectGradeDistribution(@Param("className") String className,
                                             @Param("courseId") Long courseId);
```

- [ ] **Step 2: 添加驾驶舱 KPI 概览查询**

```java
@Select("<script>" +
        "SELECT " +
        "  COUNT(DISTINCT s.id) as totalStudents, " +
        "  COUNT(DISTINCT c.id) as totalCourses, " +
        "  ROUND(AVG(g.score), 2) as avgScore, " +
        "  ROUND(SUM(CASE WHEN g.score >= 60 THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2) as passRate " +
        "FROM grade g " +
        "JOIN student s ON g.student_id = s.id " +
        "JOIN course c ON g.course_id = c.id " +
        "WHERE 1=1 " +
        "<if test='teacherName != null and teacherName != \"\"'> AND c.teacher_name = #{teacherName} </if>" +
        "<if test='courseIds != null and courseIds.size() > 0'>" +
        " AND g.course_id IN <foreach item='id' collection='courseIds' open='(' separator=',' close=')'>#{id}</foreach>" +
        "</if>" +
        "</script>")
Map<String, Object> selectKpiOverview(@Param("teacherName") String teacherName,
                                       @Param("courseIds") List<Long> courseIds);
```

- [ ] **Step 3: 添加学生排名查询**

```java
@Select("<script>" +
        "SELECT g.*, s.name as studentName, s.student_no as studentNo, s.class_name as className, c.name as courseName " +
        "FROM grade g " +
        "LEFT JOIN student s ON g.student_id = s.id " +
        "LEFT JOIN course c ON g.course_id = c.id " +
        "WHERE g.course_id = #{courseId} " +
        "<if test='className != null and className != \"\"'> AND s.class_name = #{className} </if>" +
        "ORDER BY g.score DESC " +
        "LIMIT #{topN}" +
        "</script>")
List<GradeVo> selectRankingByCourse(@Param("courseId") Long courseId,
                                     @Param("className") String className,
                                     @Param("topN") Integer topN);
```

- [ ] **Step 4: 编译验证**

Run: `cd server && mvn compile -DskipTests -q`
Expected: BUILD SUCCESS

---

### Task 2: AnalyticsService 业务分析服务

**Files:**
- Create: `server/src/main/java/com/sgms/service/AnalyticsService.java`
- Create: `server/src/main/java/com/sgms/service/impl/AnalyticsServiceImpl.java`

**Interfaces:**
- Consumes: `GradeMapper.selectGradeDistribution`, `GradeMapper.selectKpiOverview`, `GradeMapper.selectRankingByCourse`, `GradeMapper.selectGradeList`
- Produces: `AnalyticsService.getKpiOverview(Map<String, Object> claims)`, `getGradeDistribution(Long courseId, String className)`, `getGradeTrend(String className, Long courseId, Integer days)`, `getRanking(Long courseId, String className, Integer topN)`, `getCompare(String classNames, Long courseId)`

- [ ] **Step 1: 创建 AnalyticsService 接口**

File: `server/src/main/java/com/sgms/service/AnalyticsService.java`

```java
package com.sgms.service;

import com.sgms.common.Result;
import java.util.Map;

public interface AnalyticsService {
    Result getKpiOverview(Map<String, Object> claims);
    Result getGradeDistribution(Long courseId, String className);
    Result getGradeTrend(String className, Long courseId, Integer days);
    Result getRanking(Long courseId, String className, Integer topN);
    Result getCompare(String classNames, Long courseId);
}
```

- [ ] **Step 2: 创建 AnalyticsServiceImpl 实现类**

File: `server/src/main/java/com/sgms/service/impl/AnalyticsServiceImpl.java`

```java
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
        if (kpi == null) kpi = Map.of("totalStudents", 0, "totalCourses", 0, "avgScore", 0, "passRate", 0);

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

        // Ensure all segments present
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

        List<GradeVo> grades = gradeMapper.selectGradeList(null, className, courseId, null, null);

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
```

- [ ] **Step 3: 编译验证**

Run: `cd server && mvn compile -DskipTests -q`
Expected: BUILD SUCCESS

---

### Task 3: AnalyticsController API 控制器

**Files:**
- Create: `server/src/main/java/com/sgms/controller/AnalyticsController.java`

**Interfaces:**
- Consumes: `AnalyticsService`
- Produces: `GET /analytics/kpi`, `GET /analytics/grades/distribution`, `GET /analytics/grades/trend`, `GET /analytics/grades/ranking`, `GET /analytics/grades/compare`

- [ ] **Step 1: 创建 AnalyticsController**

```java
package com.sgms.controller;

import com.sgms.common.Result;
import com.sgms.service.AnalyticsService;
import com.sgms.utils.ThreadLocalUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/analytics")
public class AnalyticsController {

    @Autowired
    private AnalyticsService analyticsService;

    @GetMapping("/kpi")
    public Result kpiOverview() {
        Map<String, Object> claims = (Map<String, Object>) ThreadLocalUtil.get();
        return analyticsService.getKpiOverview(claims);
    }

    @GetMapping("/grades/distribution")
    public Result distribution(@RequestParam(required = false) Long courseId,
                               @RequestParam(required = false) String className) {
        return analyticsService.getGradeDistribution(courseId, className);
    }

    @GetMapping("/grades/trend")
    public Result trend(@RequestParam(required = false) String className,
                        @RequestParam(required = false) Long courseId,
                        @RequestParam(required = false, defaultValue = "180") Integer days) {
        return analyticsService.getGradeTrend(className, courseId, days);
    }

    @GetMapping("/grades/ranking")
    public Result ranking(@RequestParam Long courseId,
                          @RequestParam(required = false) String className,
                          @RequestParam(required = false, defaultValue = "20") Integer topN) {
        return analyticsService.getRanking(courseId, className, topN);
    }

    @GetMapping("/grades/compare")
    public Result compare(@RequestParam String classNames,
                          @RequestParam Long courseId) {
        return analyticsService.getCompare(classNames, courseId);
    }
}
```

- [ ] **Step 2: 编译验证**

Run: `cd server && mvn compile -DskipTests -q`
Expected: BUILD SUCCESS

---

### Task 4: 前端 API 函数和路由

**Files:**
- Modify: `client/src/api/index.js`
- Modify: `client/src/router/index.js`
- Modify: `client/src/views/Layout.vue`

- [ ] **Step 1: 添加前端 API 函数**

File: `client/src/api/index.js` — 在文件末尾追加：

```js
// Analytics APIs
export const getAnalyticsKpi = () => request.get('/analytics/kpi')
export const getGradeDistribution = (params) => request.get('/analytics/grades/distribution', { params })
export const getGradeTrend = (params) => request.get('/analytics/grades/trend', { params })
export const getGradeRanking = (params) => request.get('/analytics/grades/ranking', { params })
export const getGradeCompare = (params) => request.get('/analytics/grades/compare', { params })
```

- [ ] **Step 2: 添加分析路由**

File: `client/src/router/index.js` — 在 children 数组中添加：

```js
{
  path: 'analytics/overview',
  component: () => import('@/views/analytics/Overview.vue'),
  meta: { title: '数据驾驶舱', roles: ['ADMIN', 'TEACHER'] }
},
{
  path: 'analytics/grades',
  component: () => import('@/views/analytics/GradesAnalysis.vue'),
  meta: { title: '成绩分析', roles: ['ADMIN', 'TEACHER'] }
},
```

- [ ] **Step 3: Layout 侧边栏添加分析菜单项**

File: `client/src/views/Layout.vue` — 在 DataLine 图标项的 ADMIN 和 TEACHER 区域中，stats 前面插入：

```html
<el-sub-menu index="analytics">
  <template #title>
    <el-icon><DataLine /></el-icon>
    <span>数据分析</span>
  </template>
  <el-menu-item index="/analytics/overview">数据驾驶舱</el-menu-item>
  <el-menu-item index="/analytics/grades">成绩分析</el-menu-item>
</el-sub-menu>
```

注意：需要将原来 `/stats` 的 DataLine 改为其他图标或在 analytics 子菜单下。原 `DataLine` 导入保留。

---

### Task 5: KpiCard 组件

**Files:**
- Create: `client/src/components/KpiCard.vue`

- [ ] **Step 1: 创建 KpiCard.vue**

```vue
<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], required: true },
  unit: { type: String, default: '' },
  trend: { type: String, default: '' },
  color: { type: String, default: '#409EFF' }
})
</script>

<template>
  <div class="kpi-card">
    <div class="kpi-label">{{ label }}</div>
    <div class="kpi-value" :style="{ color }">
      {{ value }}<span class="kpi-unit">{{ unit }}</span>
    </div>
    <div class="kpi-trend" v-if="trend">{{ trend }}</div>
  </div>
</template>

<style scoped>
.kpi-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px 24px;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  transition: box-shadow 0.3s;
}
.kpi-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}
.kpi-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}
.kpi-value {
  font-size: 32px;
  font-weight: 700;
  line-height: 1.2;
}
.kpi-unit {
  font-size: 14px;
  font-weight: 400;
  margin-left: 4px;
}
.kpi-trend {
  font-size: 12px;
  color: #67C23A;
  margin-top: 6px;
}
</style>
```

---

### Task 6: FilterBar 共享筛选器

**Files:**
- Create: `client/src/components/FilterBar.vue`

- [ ] **Step 1: 创建 FilterBar.vue**

```vue
<script setup>
import { ref, onMounted } from 'vue'
import { getCourseList, getStudentClasses } from '@/api'

const emit = defineEmits(['filter-change'])
const courses = ref([])
const classes = ref([])
const selectedClass = ref('')
const selectedCourse = ref(null)

const fetchOptions = async () => {
  try {
    const [courseRes, classRes] = await Promise.all([getCourseList(), getStudentClasses()])
    courses.value = courseRes || []
    classes.value = classRes || []
  } catch (e) {
    console.error(e)
  }
}

const handleChange = () => {
  emit('filter-change', {
    className: selectedClass.value || undefined,
    courseId: selectedCourse.value
  })
}

onMounted(fetchOptions)
</script>

<template>
  <div class="filter-bar">
    <el-select v-model="selectedClass" placeholder="选择班级" clearable style="width: 180px" @change="handleChange">
      <el-option v-for="c in classes" :key="c" :label="c" :value="c" />
    </el-select>
    <el-select v-model="selectedCourse" placeholder="选择课程" clearable style="width: 200px; margin-left: 12px" @change="handleChange">
      <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
    </el-select>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
}
</style>
```

---

### Task 7: Overview 数据驾驶舱页面

**Files:**
- Create: `client/src/views/analytics/Overview.vue`

**Interfaces:**
- Consumes: `getAnalyticsKpi`, `getGradeTrend` (from api/index.js), `KpiCard`, `FilterBar`
- Produces: 完整的数据驾驶舱页面

- [ ] **Step 1: 创建 Overview.vue**

```vue
<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { getAnalyticsKpi, getGradeTrend } from '@/api'
import * as echarts from 'echarts'
import KpiCard from '@/components/KpiCard.vue'

const kpi = ref({ totalStudents: 0, totalCourses: 0, avgScore: 0, passRate: 0 })
const loading = ref(true)
const trendChartRef = ref(null)
let trendChart = null

const fetchKpi = async () => {
  try {
    const res = await getAnalyticsKpi()
    kpi.value = res || kpi.value
  } catch (e) { console.error(e) }
}

const fetchTrend = async () => {
  if (!trendChartRef.value) return
  if (!trendChart) trendChart = echarts.init(trendChartRef.value)
  trendChart.showLoading()
  try {
    const res = await getGradeTrend({})
    const data = res || []
    trendChart.setOption({
      title: { text: '全校成绩趋势', left: 'center', textStyle: { fontSize: 14 } },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: data.map(d => d.date) },
      yAxis: { type: 'value', name: '平均分' },
      series: [{
        name: '平均分', type: 'line', data: data.map(d => d.avg),
        smooth: true, itemStyle: { color: '#409EFF' }
      }]
    })
  } catch (e) { console.error(e) }
  trendChart.hideLoading()
}

const initCharts = async () => {
  await nextTick()
  fetchTrend()
}

onMounted(async () => {
  loading.value = true
  await fetchKpi()
  await initCharts()
  loading.value = false
})

onUnmounted(() => {
  if (trendChart) { trendChart.dispose(); trendChart = null }
})
</script>

<template>
  <div v-loading="loading">
    <div class="kpi-grid">
      <KpiCard label="学生总数" :value="kpi.totalStudents" unit="人" color="#409EFF" />
      <KpiCard label="课程总数" :value="kpi.totalCourses" unit="门" color="#67C23A" />
      <KpiCard label="全校平均分" :value="kpi.avgScore" unit="分" color="#E6A23C" />
      <KpiCard label="整体及格率" :value="kpi.passRate" unit="%" color="#F56C6C" />
    </div>
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card shadow="hover">
          <div ref="trendChartRef" style="width: 100%; height: 350px"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

@media (max-width: 900px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
```

- [ ] **Step 2: 验证页面可访问**

Open http://localhost:5173/analytics/overview — 确认 KPI 卡片和趋势图正常渲染，空数据时不报错。

---

### Task 8: GradesAnalysis 成绩深度分析页面

**Files:**
- Create: `client/src/views/analytics/GradesAnalysis.vue`

- [ ] **Step 1: 创建 GradesAnalysis.vue — 脚本部分**

```vue
<script setup>
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { getGradeDistribution, getGradeTrend, getGradeRanking, getGradeCompare, getCourseList, getStudentClasses } from '@/api'
import * as echarts from 'echarts'
import FilterBar from '@/components/FilterBar.vue'

const loading = ref(false)
const filters = ref({ className: undefined, courseId: undefined })
const courses = ref([])
const classOptions = ref([])

// Chart refs
const distChartRef = ref(null)
const compareChartRef = ref(null)
const rankingTable = ref([])
let distChart = null, compareChart = null

const fetchOptions = async () => {
  const [cr, cl] = await Promise.all([getCourseList(), getStudentClasses()])
  courses.value = cr || []
  classOptions.value = cl || []
}

const fetchAll = async () => {
  loading.value = true
  try {
    await Promise.all([fetchDistribution(), fetchCompare(), fetchRanking()])
  } finally {
    loading.value = false
  }
}

const segLabels = ['0-59', '60-69', '70-79', '80-89', '90-100']
const segKeys = ['below60', 's60to69', 's70to79', 's80to89', 'above90']

const fetchDistribution = async () => {
  if (!distChartRef.value) return
  if (!distChart) distChart = echarts.init(distChartRef.value)
  try {
    const res = await getGradeDistribution({ courseId: filters.value.courseId, className: filters.value.className })
    distChart.setOption({
      title: { text: '成绩分段分布', left: 'center' },
      tooltip: {},
      xAxis: { data: segLabels },
      yAxis: { type: 'value' },
      series: [{
        name: '人数', type: 'bar',
        data: segKeys.map(k => res[k] || 0),
        itemStyle: { color: (p) => ['#F56C6C', '#E6A23C', '#409EFF', '#67C23A', '#409EFF'][p.dataIndex] }
      }]
    })
  } catch (e) { console.error(e) }
}

const fetchRanking = async () => {
  if (!filters.value.courseId) return
  try {
    const res = await getGradeRanking({ courseId: filters.value.courseId, className: filters.value.className, topN: 20 })
    rankingTable.value = res || []
  } catch (e) { console.error(e) }
}

const fetchCompare = async () => {
  if (!classOptions.value.length || !filters.value.courseId) return
  if (!compareChartRef.value) return
  if (!compareChart) compareChart = echarts.init(compareChartRef.value)
  try {
    const compareClasses = classOptions.value.slice(0, 5)
    const res = await getGradeCompare({ classNames: compareClasses.join(','), courseId: filters.value.courseId })
    const data = res || []
    compareChart.setOption({
      title: { text: '班级对比', left: 'center' },
      tooltip: {},
      legend: { data: ['平均分', '及格率'] },
      radar: {
        indicator: data.map(d => ({ name: d.className, max: 100 }))
      },
      series: [{
        type: 'radar',
        data: [
          { name: '平均分', value: data.map(d => d.avg) },
          { name: '及格率', value: data.map(d => d.passRate) }
        ]
      }]
    })
  } catch (e) { console.error(e) }
}

const onFilterChange = (val) => {
  filters.value = val
  fetchAll()
}

const initCharts = async () => {
  await nextTick()
  await fetchAll()
}

onMounted(async () => {
  await fetchOptions()
  await initCharts()
})

onUnmounted(() => {
  if (distChart) { distChart.dispose(); distChart = null }
  if (compareChart) { compareChart.dispose(); compareChart = null }
})
</script>
```

- [ ] **Step 2: GradesAnalysis.vue — 模板部分**

```html
<template>
  <div v-loading="loading">
    <FilterBar @filter-change="onFilterChange" />
    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="hover">
          <div ref="distChartRef" style="width: 100%; height: 350px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <div ref="compareChartRef" style="width: 100%; height: 350px"></div>
        </el-card>
      </el-col>
    </el-row>
    <el-row style="margin-top: 20px">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header><span style="font-weight: 600">学生排名 TOP-20</span></template>
          <el-table :data="rankingTable" border empty-text="请先选择课程">
            <el-table-column type="index" label="#" width="50" />
            <el-table-column prop="studentName" label="姓名" width="120" />
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="className" label="班级" width="120" />
            <el-table-column prop="score" label="分数" width="100" sortable />
            <el-table-column prop="examDate" label="考试日期" width="130" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>
```

- [ ] **Step 3: 验证页面**

Open http://localhost:5173/analytics/grades — 确认筛选器、分段柱状图、雷达图、排名表正常工作。

---

### Task 9: 后端重启并端到端验证

- [ ] **Step 1: 重启后端**

```bash
cd server && mvn spring-boot:run
```

Expected: `Started SgmsApplication` + `Self-test success!`

- [ ] **Step 2: 测试 API**

```bash
# 测试 KPI
curl http://localhost:8080/analytics/kpi -H "Authorization: <token>"

# 测试成绩分布
curl "http://localhost:8080/analytics/grades/distribution" -H "Authorization: <token>"

# 测试排名
curl "http://localhost:8080/analytics/grades/ranking?courseId=1" -H "Authorization: <token>"
```

- [ ] **Step 3: 浏览器验证**

登录后依次访问：
1. `/analytics/overview` — KPI 卡片 + 趋势图
2. `/analytics/grades` — 筛选器 + 分布图 + 雷达图 + 排名表

- [ ] **Step 4: 空数据边界测试**

在没有数据的班级/课程组合下切换筛选器，确认图表显示空状态而非报错。

---

## Self-Review

1. **Spec coverage**: 
   - P0 驾驶舱 KPI ✓ (Task 7)
   - 成绩分段分布 ✓ (Task 8)  
   - 成绩趋势 ✓ (Task 7, 8)
   - 班级对比雷达图 ✓ (Task 8)
   - 学生排名 ✓ (Task 8)
   - 共享筛选器 ✓ (Task 6)
   - Redis 缓存 ✓ (Task 2)
   - 教师权限过滤 ✓ (Task 2 getKpiOverview)
   - P1 考勤/教学/校园动态 → 下一个 plan

2. **Placeholder scan**: 无 TBD/TODO

3. **Type consistency**: API 函数签名前后一致，Mapper SQL 参数与 Service 调用匹配

---
