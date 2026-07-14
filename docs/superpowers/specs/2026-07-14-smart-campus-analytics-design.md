# 智慧校园分析中心 - 设计方案

> 状态：已确认 | 日期：2026-07-14

## 1. 项目定位

基于现有 SGMS（学生成绩管理系统）渐进升级为**智慧校园数据分析中心**。在教育垂直场景下，为管理员、教师、学生提供多维度的数据可视化分析能力。

### 目标用户

| 角色 | 核心诉求 |
|------|----------|
| **管理员** | 全校数据总览、异常预警、全局报表 |
| **教师** | 所教班级/课程成绩分析、考勤统计、学生排名 |
| **学生** | 个人成绩分析、学习趋势、考试记录 |

## 2. 技术栈（基于现有）

```
前端：Vue 3 + Vite + Element Plus + ECharts 5 + Pinia
后端：Spring Boot 3.2 + MyBatis-Plus + Redis + MySQL
AI：  Spring AI + DeepSeek（ChatClient Streaming）
部署：单机 / Docker Compose
```

## 3. 架构设计

### 整体架构

```
┌──────────────────────────────────────────────────────┐
│                  数据驾驶舱 (Dashboard)                │
│    KPI 概览卡片 | 全校数据总览 | 异常告警 | 快捷入口    │
├─────────────┬──────────────┬─────────────┬────────────┤
│  成绩分析    │   考勤分析    │  教学分析    │  校园动态   │
│  模块       │   模块       │  模块       │  模块      │
├─────────────┴──────────────┴─────────────┴────────────┤
│      共享组件层：全局筛选器 | 图表下钻 | 数据导出        │
├──────────────────────────────────────────────────────┤
│      业务服务层：AnalyticsService（新）+ 现有 Service   │
├──────────────────────────────────────────────────────┤
│      数据层：MySQL（grade/student/course/attendance）   │
│              + Redis 缓存（TTL 2h，变更自动失效）        │
└──────────────────────────────────────────────────────┘
```

### 路由设计

| 路径 | 模块 | 权限 |
|------|------|------|
| `/analytics/overview` | 数据驾驶舱 | ADMIN, TEACHER |
| `/analytics/grades` | 成绩分析 | ADMIN, TEACHER |
| `/analytics/attendance` | 考勤分析 | ADMIN, TEACHER |
| `/analytics/teaching` | 教学分析 | ADMIN, TEACHER |
| `/analytics/activities` | 校园动态 | ALL |
| `/analytics/my` | 我的学习分析 | STUDENT |

## 4. 模块详细设计

### 4.1 数据驾驶舱（Overview）

- **6 个 KPI 卡片**：学生总数、课程总数、全校平均分、整体及格率、今日缺勤人数、未读公告数
- **班级成绩排行柱状图**：Top-5 / Bottom-5
- **近期考试趋势折线图**
- **异常告警列表**：不及格学生数 > 3 的班级、缺勤率 > 10% 的班级

### 4.2 成绩分析模块（Grades）

| 图表 | 类型 | 说明 |
|------|------|------|
| 成绩分段分布 | 柱状图 | 0-59/60-69/70-79/80-89/90-100 五段人数 |
| 班级对比 | 雷达图 | 多班级多课程的平均分对比 |
| 成绩趋势 | 折线图 | 按考试时间维度的成绩变化 |
| 学生排名 | 表格+柱状 | Top-N 排名列表，支持下钻到个人 |
| 分数分布 | 箱线图 | 各科目分数分布情况 |

**API**：
- `GET /analytics/grades/distribution?className=&courseId=` → 分段分布
- `GET /analytics/grades/trend?className=&courseId=&days=` → 趋势数据
- `GET /analytics/grades/ranking?className=&courseId=&topN=` → 排名数据
- `GET /analytics/grades/compare?classNames=&courseId=` → 班级对比

### 4.3 考勤分析模块（Attendance）

| 图表 | 类型 | 说明 |
|------|------|------|
| 出勤率概览 | 饼图 | 出勤/迟到/缺勤三类占比 |
| 缺勤趋势 | 折线图 | 按日/周/月的缺勤率变化 |
| 班级出勤对比 | 柱状图 | 各班出勤率排名 |
| 个人考勤明细 | 表格 | 学生考勤记录列表 |

**API**：
- `GET /analytics/attendance/overview?className=&dateRange=` → 出勤概览
- `GET /analytics/attendance/trend?className=&granularity=` → 趋势数据
- `GET /analytics/attendance/detail?studentId=&dateRange=` → 个人明细

### 4.4 教学分析模块（Teaching）

| 图表 | 类型 | 说明 |
|------|------|------|
| 教师课程均分 | 柱状图 | 每位教师所教课程的平均分对比 |
| 课程及格率 | 横向柱状图 | 各课程及格率排行 |
| 教学质量趋势 | 折线图 | 同一课程逐学期的成绩变化 |

### 4.5 校园动态模块（Activities）

| 图表 | 类型 | 说明 |
|------|------|------|
| 公告发布统计 | 柱状图 | 按月份的公告/问答/讨论数量 |
| 互动活跃度 | 折线图 | 回复数量趋势 |
| 最新公告列表 | 列表 | 可点击跳转到互动中心 |

### 4.6 学生个人分析（My）

- 个人成绩卡片（均分、排名、优势/薄弱科目）
- 成绩趋势折线图
- 各科成绩雷达图

## 5. 共享组件

### 全局筛选器
- 时间范围选择器（本学期/本年度/自定义）
- 班级选择器（下拉多选）
- 课程选择器（联动班级）

### 图表下钻
- 点击图表数据点 → 弹窗或路由跳转到明细列表
- 示例：点击班级均分柱 → 打开该班学生成绩列表

### 数据导出
- 图表导出为图片（ECharts toolbox）
- 表格数据导出为 Excel（EasyExcel）
- 分析报告导出为 PDF（iTextPDF）

## 6. 后端新增 API

| 接口 | 方法 | 缓存 | 说明 |
|------|------|------|------|
| `/analytics/overview/kpi` | GET | Redis 30min | 驾驶舱 KPI 数据 |
| `/analytics/grades/distribution` | GET | Redis 2h | 成绩分段分布 |
| `/analytics/grades/trend` | GET | Redis 2h | 成绩趋势 |
| `/analytics/grades/ranking` | GET | 不缓存 | 学生排名 |
| `/analytics/grades/compare` | GET | Redis 2h | 班级对比 |
| `/analytics/attendance/overview` | GET | Redis 30min | 考勤概览 |
| `/analytics/attendance/trend` | GET | Redis 1h | 考勤趋势 |
| `/analytics/teaching/course-stats` | GET | Redis 2h | 课程统计 |
| `/analytics/teaching/teacher-stats` | GET | Redis 2h | 教师统计 |
| `/analytics/activities/stats` | GET | Redis 30min | 活动统计 |

## 7. AI Agent 扩展

新增 Agent 工具对接分析模块：
- `analyze_attendance` - 考勤异常分析
- `analyze_teaching_quality` - 教学质量评估
- `generate_weekly_report` - 生成周报

## 8. 实施优先级

| 阶段 | 内容 | 文件 |
|------|------|------|
| P0 核心 | 驾驶舱 KPI + 成绩分布 + 成绩趋势 | Dashboard/Stats 扩展 |
| P1 扩展 | 考勤分析模块 + 班级雷达图对比 | 新模块 |
| P2 深入 | 教学分析 + 学生个人分析 | 新模块 |
| P3 增强 | 校园动态 + 数据导出 | 新模块 |

## 9. 不影响现有功能

- 现有 CRUD 页面（学生管理、课程管理、成绩管理等）保持不变
- 现有 AI 助手保持正常运行
- 新增的路由和分析页面独立于现有模块
