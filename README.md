# 🏗️ 专家评审系统 (Expert Review System)

> **让专业评审更高效、更透明、更智能** — 一站式专家评审管理平台，覆盖项目创建、专家分配、实时评分、审核流转到统计分析的完整业务闭环。

---

## 🛠 技术栈

| 层级 | 技术 |
|:-----|:-----|
| **Frontend** | HTML5 + CSS3 + jQuery 3.7 + ECharts 5.5 + XLSX.js + jsPDF + html2canvas |
| **Backend** | Java 17 + Spring Boot 2.7.18 + MyBatis-Plus 3.5.5 + Spring Security + JWT |
| **Database** | MySQL 8.0 (生产) + H2 (测试) — 多数据库支持 |
| **Testing** | JUnit 5 + Spring Boot Test + H2 内存数据库 |
| **Infra** | Docker + Docker Compose + Nginx |

---

## 🚀 启动指南 (How to Run)

1. 确保 Docker Desktop 已启动
2. 在根目录执行：`docker compose up --build`
3. 等待容器启动完成（首次构建约3-5分钟）
4. 访问前端：http://localhost:3000
5. 访问后端API：http://localhost:8000

---

## 🔗 服务地址 (Services)

| 服务 | 地址 |
|:-----|:-----|
| Frontend | http://localhost:3000 |
| Backend API | http://localhost:8000 |
| Database (MySQL) | localhost:3306 |

---

## 🧪 测试账号

| 角色 | 用户名 | 密码 |
|:-----|:-------|:-----|
| 管理员 | admin | 123456 |
| 专家 | expert1 | 123456 |
| 专家 | expert2 | 123456 |
| 专家 | expert3 | 123456 |
| 普通用户 | user1 | 123456 |

---

## 🏗️ 系统架构

```mermaid
graph TB
    User[用户浏览器] --> Nginx[Nginx :3000]
    Nginx -->|静态资源| Frontend[HTML/CSS/jQuery]
    Nginx -->|/api/| Backend[Spring Boot :8000]
    Backend --> Security[Spring Security + JWT]
    Security --> Controller[Controller层]
    Controller --> Service[Service层]
    Service --> MyBatisPlus[MyBatis-Plus]
    MyBatisPlus --> MySQL[(MySQL :3306)]
    MyBatisPlus -.->|测试| H2[(H2 内存数据库)]
```

### 核心模块职责

- **AuthController** — 用户认证（登录/注册）
- **UserController** — 用户管理（CRUD/角色/状态）
- **ProjectController** — 项目管理（CRUD/模板/批量/归档）
- **ScoreController** — 评分管理（评分/提交/审核/驳回）
- **StatisticsController** — 统计分析（多维度数据 + 异常提醒 + 自定义报表）
- **NotificationController** — 系统通知（实时推送）

---

## 💾 数据库设计

```mermaid
erDiagram
    sys_user ||--o{ project_expert : "分配"
    sys_user ||--o{ score_record : "评分"
    sys_user ||--o{ sys_notification : "接收通知"
    review_project ||--o{ score_item : "包含评分项"
    review_project ||--o{ project_expert : "分配专家"
    review_project ||--o{ score_record : "评分记录"
    score_item ||--o{ score_record : "被评分"
    score_record ||--o{ score_history : "修改历史"

    sys_user {
        bigint id PK
        varchar username UK
        varchar password
        varchar real_name
        varchar role
        tinyint status
    }
    review_project {
        bigint id PK
        varchar name
        varchar status
        tinyint is_template
        decimal total_score
    }
    score_item {
        bigint id PK
        bigint project_id FK
        varchar name
        decimal max_score
        decimal weight
    }
    project_expert {
        bigint id PK
        bigint project_id FK
        bigint expert_id FK
        varchar status
    }
    score_record {
        bigint id PK
        bigint project_id FK
        bigint score_item_id FK
        bigint expert_id FK
        decimal score
        varchar status
    }
    score_history {
        bigint id PK
        bigint score_record_id FK
        decimal old_score
        decimal new_score
    }
```

| 参数 | 值 |
|:-----|:---|
| Database Type | MySQL 8.0 (生产) / H2 (测试) |
| Character Set | utf8mb4 |
| Host (容器内) | db:3306 |

---

## 📷 核心功能

### 1. 用户认证
- 现代化登录/注册界面
- JWT Token 无状态认证
- 基于角色的访问控制（ADMIN/EXPERT/USER）
- 会话管理与自动过期跳转

### 2. 项目管理
- 项目 CRUD 操作（含批量操作）
- 动态评分项配置（名称/满分/权重）
- 项目状态管理（草稿→进行中→已完成→已归档）
- 项目模板（从模板快速创建）
- 专家自动分配与通知

### 3. 用户管理
- 用户 CRUD 操作
- 角色分配（单选，管理员不可修改自身角色）
- 状态管理（管理员不可禁用自身）
- 密码重置

### 4. 评分系统
- 实时评分保存
- 评分项独立打分与评语
- 自动流转（全部完成时项目自动标记完成）
- 评分提交与审核（管理员审核/驳回）
- 评分修改历史追溯
- **评分异常提醒**（超期检测/评分偏差>30%/驳回通知/无进展检测）

### 5. 统计分析
- 多维度 ECharts 图表展示
- 项目状态分布饼图
- 评分项平均分对比
- 专家工作量统计
- Excel 导出（XLSX.js）
- PDF 报告生成（jsPDF + html2canvas）
- **自定义报表生成器**（项目评分汇总/专家评分明细/评分对比分析/评审进度报告）

### 6. 个人中心
- 个人信息编辑（数据同步至页面顶部）
- 密码修改
- 通知列表与已读管理

---

## 📂 项目结构

```
label-3477/
├── README.md                    # 项目文档
├── docker-compose.yml           # Docker 编排（3服务：db/backend/frontend）
├── db/
│   └── init.sql                 # 数据库初始化（建表+种子数据）
├── backend/                     # Spring Boot 后端
│   ├── Dockerfile               # 多阶段构建（Maven构建+JRE运行）
│   ├── pom.xml                  # Maven依赖（含H2测试依赖）
│   ├── settings.xml             # Maven 阿里云镜像
│   └── src/
│       ├── main/java/com/expert/
│       │   ├── ExpertReviewApplication.java
│       │   ├── common/          # 统一响应体 Result<T>
│       │   ├── config/          # MyBatis-Plus + DataInitializer
│       │   ├── controller/      # REST API 控制器（6个）
│       │   ├── dto/             # 数据传输对象
│       │   ├── entity/          # 数据库实体
│       │   ├── exception/       # 全局异常处理
│       │   ├── mapper/          # MyBatis-Plus Mapper
│       │   ├── security/        # JWT + Spring Security
│       │   └── service/         # 业务逻辑层
│       └── test/
│           ├── java/com/expert/
│           │   └── service/     # JUnit 5 测试（3个测试类）
│           └── resources/
│               ├── application-test.yml  # H2测试配置
│               └── schema-h2.sql         # H2建表脚本
└── frontend/                    # jQuery 前端
    ├── Dockerfile               # Nginx Alpine镜像
    ├── nginx.conf               # Nginx 反向代理+缓存配置
    ├── index.html               # 主框架（侧边栏+路由+CDN）
    ├── login.html               # 登录/注册页
    ├── css/style.css            # 全局样式
    ├── js/
    │   ├── api.js               # jQuery $.ajax API封装 + Toast + Confirm
    │   └── app.js               # 主框架路由逻辑（SPA）
    └── pages/                   # 子页面（6个）
        ├── dashboard.html       # 仪表盘（含异常提醒）
        ├── projects.html        # 项目管理
        ├── users.html           # 用户管理
        ├── scoring.html         # 评分管理
        ├── statistics.html      # 统计分析（含自定义报表）
        └── profile.html         # 个人中心
```

---

## 🔧 专业工程实践

### 1. 日志系统
- 使用 SLF4J + Logback 标准日志框架
- 按模块分级（INFO/DEBUG/WARN/ERROR）
- 关键操作均有日志记录（登录、评分、删除等）

### 2. 错误处理
- `GlobalExceptionHandler` 统一异常处理
- `BusinessException` 业务异常与友好提示
- 前端拦截器统一处理 + 消息去重（2秒内不重复）
- 无原生 alert/confirm，全部使用自定义 Toast/Modal

### 3. 数据校验
- 后端：`@Valid` + `@NotBlank` + `@Size` 注解校验
- 前端：邮箱/手机号格式校验（空值允许提交）
- 关联数据删除前置检查（友好提示）

### 4. 接口设计
- RESTful API 规范
- 统一响应体 `{code, message, data}`
- JWT Bearer Token 认证
- `@PreAuthorize` 方法级权限控制

### 5. 测试体系
- JUnit 5 + Spring Boot Test
- H2 内存数据库隔离测试环境
- 3个核心测试类：AuthServiceTest、ProjectServiceTest、ScoreServiceTest
- 覆盖认证、CRUD、状态流转、评分审核等核心业务

### 6. 生产级特性清单

| 维度 | 状态 |
|:-----|:-----|
| ✅ 响应式布局 | 已实现 |
| ✅ 数据持久化 (Docker Volume) | 已实现 |
| ✅ 模块化架构 | 已实现 |
| ✅ RBAC 权限控制 | 已实现 |
| ✅ UTF-8 中文支持 | 已实现 |
| ✅ BCrypt 密码加密 | 已实现 |
| ✅ CORS 跨域配置 | 已实现 |
| ✅ 数据种子初始化 | 已实现 |
| ✅ 运行时密码修复 (DataInitializer) | 已实现 |
| ✅ 前端消息去重 | 已实现 |
| ✅ 多阶段 Docker 构建 | 已实现 |
| ✅ 多数据库支持 (MySQL + H2) | 已实现 |
| ✅ JUnit 单元测试 | 已实现 |
| ✅ 评分异常提醒 | 已实现 |
| ✅ 自定义报表生成器 | 已实现 |

---

## 🔑 关键实现路径

1. **数据库设计** → 7张核心表覆盖用户、项目、评分、通知
2. **后端服务搭建** → Spring Boot + MyBatis-Plus + JWT 安全认证
3. **评分流转引擎** → DRAFT → SUBMITTED → APPROVED/REJECTED 状态机
4. **前端交互实现** → jQuery SPA 架构 + 动态页面加载
5. **可视化分析** → ECharts 多维度图表 + Excel/PDF 导出
6. **异常监控** → 评分偏差检测 + 超期预警 + 仪表盘实时展示
7. **自定义报表** → 4种报表类型 + 多维度筛选 + Excel导出
