# SGMS (Smart Grade Management System) 项目深度解析文档

本文档旨在帮助开发者快速理解 SGMS 项目的核心架构、业务流程及关键技术实现。

## 1. 系统架构概览 (System Architecture)

本系统采用标准的 **前后端分离 (Frontend-Backend Separation)** 架构。

### 1.1 技术栈 (Tech Stack)

| 层级 | 技术组件 | 说明 |
| :--- | :--- | :--- |
| **前端 (Frontend)** | **Vue 3** | 核心框架，使用 Composition API |
| | **Element Plus** | UI 组件库，提供美观的界面 |
| | **Axios** | HTTP 客户端，负责与后端通信 |
| | **Pinia** | 状态管理 (如用户信息存储) |
| **后端 (Backend)** | **Spring Boot 3** | 核心框架，提供 RESTful API |
| | **MyBatis-Plus** | ORM 框架，简化数据库操作 |
| | **Spring AI** | 集成阿里云 DashScope 大模型 |
| | **Redis** | 缓存支持 (如验证码、热点数据) |
| | **JWT** | 无状态身份认证 |
| **数据 (Data)** | **MySQL 8.0** | 关系型数据库 |

### 1.2 目录结构映射 (Directory Mapping)

```mermaid
graph TD
    Root[项目根目录]
    Client[client/ (前端)] --> Views[src/views/ (页面视图)]
    Client --> API[src/api/ (接口定义)]
    Server[server/ (后端)] --> Controller[controller/ (接口层)]
    Server --> Service[service/ (业务逻辑层)]
    Server --> Mapper[mapper/ (数据访问层)]
    Server --> Entity[pojo/ (实体类)]
```

---

## 2. 核心业务流程图 (Core Business Flowcharts)

### 2.1 用户登录与鉴权流程 (Login & Auth)

这是系统的入口，保证了安全性。

```mermaid
sequenceDiagram
    participant User as 用户
    participant Frontend as 前端 (Vue)
    participant Backend as 后端 (Controller)
    participant DB as 数据库/Redis

    User->>Frontend: 输入用户名/密码
    Frontend->>Backend: POST /login
    Backend->>DB: 校验账号密码
    alt 校验成功
        Backend->>Backend: 生成 JWT Token
        Backend-->>Frontend: 返回 Token + 用户信息
        Frontend->>Frontend: 存储 Token (localStorage)
        Frontend->>User: 跳转至首页
    else 校验失败
        Backend-->>Frontend: 返回 401 错误
        Frontend->>User: 提示"账号或密码错误"
    end

    Note over Frontend, Backend: 后续请求都会在 Header 中携带 Authorization: Bearer {Token}
```

### 2.2 AI 智能分析报告生成流程 (AI Analysis)

这是本项目的核心亮点，展示了如何利用 AI 处理业务数据。

```mermaid
sequenceDiagram
    participant Teacher as 老师
    participant Frontend as 前端 (Stats.vue)
    participant Backend as 后端 (AiController)
    participant AI as 阿里云 DashScope

    Teacher->>Frontend: 点击"生成智能报告"
    Frontend->>Backend: POST /ai/class-analysis/stream (携带班级成绩数据)
    Backend->>Backend: 组装 Prompt (提示词 + 成绩JSON)
    Backend->>AI: 发送请求 (Stream 模式)
    loop 流式响应 (SSE)
        AI-->>Backend: 推送部分文本 (Chunk)
        Backend-->>Frontend: 推送部分文本 (SSE Event)
        Frontend->>Frontend: 实时渲染 Markdown
    end
    Frontend->>Teacher: 展示完整报告
```

### 2.3 成绩录入与管理流程 (Grade Management)

常规业务功能的代表。

```mermaid
flowchart LR
    A[开始] --> B{选择操作}
    B -->|单个录入| C[填写表单]
    B -->|批量导入| D[上传 Excel]
    
    C --> E[前端校验 (JSR-303对应)]
    D --> F[解析 Excel (EasyExcel)]
    
    E --> G[调用后端 API]
    F --> G
    
    G --> H[Service 层逻辑处理]
    H --> I{数据合法?}
    I -->|是| J[写入 MySQL]
    I -->|否| K[抛出异常/返回错误]
    
    J --> L[更新 Redis 缓存]
    L --> M[返回成功]
```

---

## 3. 关键代码导读 (Key Code Guide)

### 3.1 统一响应结构 (Result.java)
所有接口都遵循统一的返回格式，方便前端处理。
- **位置**: `server/src/main/java/com/sgms/common/Result.java`
- **结构**: `{ code: 200, message: "success", data: ... }`

### 3.2 全局异常处理 (GlobalExceptionHandler.java)
捕获系统中的所有意外，优雅地告诉前端发生了什么。
- **位置**: `server/src/main/java/com/sgms/exception/GlobalExceptionHandler.java`

### 3.3 AI 服务实现 (AiServiceImpl.java)
对接大模型的具体逻辑，包含 Prompt 的管理和流式调用的封装。
- **位置**: `server/src/main/java/com/sgms/service/impl/AiServiceImpl.java`

### 3.4 权限拦截器 (LoginInterceptor.java)
在请求到达 Controller 之前，检查 Token 是否有效。
- **位置**: `server/src/main/java/com/sgms/interceptor/LoginInterceptor.java`

---

## 4. 数据库设计 (Database Design)

核心 E-R 关系如下：

- **SysUser (系统用户)**: 管理员、老师、学生账号基类。
- **Student (学生)**: 关联 SysUser，存储学号、班级等信息。
- **Course (课程)**: 存储课程元数据。
- **Grade (成绩)**: **核心表**，关联 Student 和 Course，存储具体分数。
  - *索引优化*: `idx_student_course` (学生ID + 课程ID)

---

## 5. 如何快速上手开发？

1.  **想改页面？** 去 `client/src/views` 找对应的 `.vue` 文件。
2.  **想改逻辑？** 去 `server/src/main/java/com/sgms/service` 找对应的 Service 类。
3.  **想看数据库？** 打开 `sgms_schema.sql` 查看表结构。
4.  **想调 AI？** 修改 `application.yml` 中的 `prompts` 配置。

希望这份文档能帮你彻底读懂 SGMS 项目！

---

## 6. 从 0 到现在的开发过程（可用于答辩讲解）

下面按“从零搭建 → 完整功能 → 优化迭代”的顺序，详细说明项目逐步完善的过程。

### 6.1 需求梳理与功能规划
- 明确三类角色：管理员、教师、学生，定义各自权限与业务边界。
- 规划核心模块：用户认证、学生管理、课程管理、成绩管理、考勤管理、数据统计、系统日志、AI 智能分析。
- 产出功能清单和页面路由结构，保证前后端接口对齐。

### 6.2 数据库与基础模型搭建
- 设计关系型数据表：`sys_user`、`student`、`course`、`grade`、`attendance`、`post`、`sys_log` 等。
- 设计主键、唯一约束与索引，保证学号、课程编号等关键字段唯一。
- 编写初始化 SQL 脚本并导入测试数据，确保系统可完整跑通。

### 6.3 后端基础框架与通用能力
- 初始化 Spring Boot 3 项目结构，搭建 Controller / Service / Mapper / POJO 分层。
- 统一返回结构 `Result`，提供全局异常处理 `GlobalExceptionHandler`。
- 引入 MyBatis-Plus 与 PageHelper，实现通用分页与动态查询。

### 6.4 用户认证与权限体系
- 实现登录接口 `/login`，生成 JWT 并在请求中校验。
- 通过拦截器解析 Token，将用户信息存入 ThreadLocal。
- 在业务层按角色进行权限控制，限制学生端不可写操作。

### 6.5 核心业务模块落地
- 学生管理：增删改查、按姓名/学号/班级检索、Excel 导出。
- 课程管理：课程基础信息维护。
- 成绩管理：批量录入、行内编辑、统计分析。
- 考勤管理：按学生查询、新增/编辑/删除记录。

### 6.6 AI 智能分析能力集成
- 对接 Spring AI + 阿里云 DashScope，封装 AI 服务层。
- 设计提示词模板，支持班级智能分析与学生个性化建议。
- 引入 SSE 流式输出，前端实时渲染 Markdown 报告。

### 6.7 系统日志与运维可观测性
- 使用 AOP 拦截业务操作，记录操作内容、方法、耗时等信息。
- 管理端新增“系统日志”页面用于审计与排查。

### 6.8 前端界面与交互体验
- Vue 3 + Element Plus 搭建统一布局与导航体系。
- 按模块实现列表页、表单弹窗、统计图表、导出等操作。
- 统一请求拦截与 Token 携带，保证接口安全性。

### 6.9 一致性与健壮性迭代
- 为核心实体补充校验注解，确保数据完整性。
- 增加关键索引，提高查询性能。
- 处理用户管理与学生信息同步问题，保证多入口修改一致性。
- 优化系统日志展示、考勤课程显示等前端细节。

### 6.10 部署与版本管理
- 配置 `.gitignore`，剔除构建产物与敏感信息。
- 整理配置与环境变量，保证本地与部署环境可复用。
- 初始化 Git 仓库并推送到 GitHub 进行版本管理。

### 6.11 当前版本能力总结
- 数据统计与 AI 分析形成项目亮点。
- 具备日志审计与导出能力，可满足答辩展示与后续扩展需求。
