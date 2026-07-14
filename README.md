# SGMS - 学生成绩管理系统

这是一个基于 **Spring Boot 3** + **Vue 3** 开发的现代化学生成绩管理系统。系统支持多角色（管理员、教师、学生）登录，提供了完整的学生管理、课程管理、成绩录入及数据统计功能。

## 🛠️ 技术栈

- **后端**: Spring Boot 3.2, MyBatis-Plus, MySQL, JWT, FastJSON2
- **前端**: Vue 3 (Composition API), Vite, Element Plus, Pinia, Axios, ECharts
- **环境**: JDK 17+, Node.js 18+, MySQL 8.0

## 🚀 快速启动

### 1. 数据库准备

1. 确保本地已安装 MySQL 数据库。
2. 创建数据库 `sgms_db` (如果脚本中未包含创建库语句)。
3. 导入项目根目录下的 SQL 脚本文件：`sgms_schema.sql`。
   - 脚本会自动创建所需的表结构（student, course, grade 等）及初始化测试数据。

### 2. 后端启动 (Server)

```bash
cd server
mvn spring-boot:run
```
*   服务默认端口: `8080`
*   Swagger 接口文档: `http://localhost:8080/doc.html` (如果集成了 Knife4j/Swagger)

### 3. 前端启动 (Client)

```bash
cd client
npm install
npm run dev
```
*   访问地址: `http://localhost:5173`

## 🔑 默认账号

系统预置了以下测试账号（密码均为 `123456`）：

| 角色 | 账号 | 权限描述 |
| --- | --- | --- |
| **管理员** | `admin` | 拥有系统所有权限，可管理学生、课程、成绩及统计数据 |
| **教师** | `teacher` | 可管理学生信息、课程信息，录入和修改成绩 |
| **学生** | `student` | 仅可查看自己的成绩单 |

## 📦 功能模块

详见 [系统功能详细说明文档](FUNCTIONALITY.md)

### 1. 用户认证
*   基于 JWT 的无状态认证机制。
*   全局拦截器实现登录校验。
*   前端路由守卫控制页面访问权限。

### 2. 智能助手 (AI Agent)
*   **自然语言交互**: 集成 LLM，支持通过对话查询成绩、分析数据。
*   **工具调用 (MCP)**: AI 可自主调用系统接口完成查询与统计任务。
*   **知识库**: 支持 RAG 检索增强生成。

### 3. 学生与课程管理
*   学生/课程信息的增删改查。
*   支持 Excel 导入导出。

### 4. 成绩管理
*   **批量录入**: 快速完成班级成绩登记。
*   **统计分析**: 多维度（班级/课程）成绩统计图表。
*   **导出**: 支持 Excel/PDF 格式导出。

### 5. 互动社区
*   发布公告与帖子，支持评论互动。

## 📁 目录结构

```
test1_15/
├── client/              # 前端项目源码 (Vue 3)
├── server/              # 后端项目源码 (Spring Boot)
├── sgms_schema.sql      # 数据库初始化脚本
└── README.md            # 项目说明文档
```
