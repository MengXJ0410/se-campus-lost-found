# 量寻失物招领 · 校园失物招领系统

> **量寻失物招领（LIANGXUN LOST & FOUND）** —— 面向高校校园的失物招领与寻物启事平台。  
> 失主发布寻物启事、拾获者发布失物招领，经管理员审核后公示；失主提交认领申请与归属证明，发布者审核并线下交接，最终确认归还完成，形成可追溯的校园物品归还闭环。

---

## 1. 项目简介

本项目为软件工程课程设计作品，选题由最初的“车票预订系统”调整为“校园失物招领系统”，在保留原有技术架构（Spring Boot 3 + MyBatis + Spring Security/JWT + MySQL 8 + Vue 3 + Element Plus + Vite）的前提下，移除了库存、支付、退款、超时取消等交易逻辑，围绕“发布 — 查询 — 匹配 — 认领 — 审核 — 交接 — 完成”重新设计了数据库、后端业务与前端页面。

系统采用前后端分离的单体分层架构，不引入微服务、消息队列等额外中间件，适合课程设计、校园公益平台原型与后续二次开发。

### 品牌与示例账号

| 项目 | 内容 |
| --- | --- |
| 系统名称 | **量寻失物招领**（LIANGXUN LOST & FOUND） |
| 示例账号 | 用户名 **`1145141919810`** / 密码 **`123456`**（登录后可在个人中心查看完整演示资料） |
| 管理员账号 | `admin` / `Admin@123` |

> 说明：注册、改密、管理员重置密码仍执行“6–32 位且同时包含字母和数字”的密码策略；示例账号 `1145141919810 / 123456` 由种子数据直接写入 BCrypt 哈希，便于课程演示直接登录。系统不采集电子邮箱，用户资料只保留手机号、性别、年级、专业、班级、学号等校园联系与学籍信息。

---

## 2. 功能概览

### 2.1 用户端

- **注册 / 登录 / 个人中心**：注册后自动登录；JWT 无状态认证；维护真实姓名、手机号、性别、年级、专业、班级、学号；修改密码。
- **信息发布与编辑**：
  - 发布“寻物启事（LOST）”或“失物招领（FOUND）”，填写标题、描述、分类、校园地点、详细位置、丢失/拾获时间，最多上传 5 张真实图片。
  - 发布后进入“待审核”，管理员审核通过后公示。
  - 发布者可在“我的发布”中管理信息：待审核/驳回/已下架状态可编辑并重新提交审核；**公示中的信息允许发布者直接编辑并立即生效（包括替换真实图片），无需先下架或重新审核**；交接中/已完成信息不可编辑。
  - 支持下架、重新公示、删除（已有认领记录的信息不可删除）。
- **信息大厅与详情**：按关键词（标题/描述/具体位置）、信息类型、物品分类、校园地点、发生时间范围查询；支持“最新发布 / 按发生时间”排序与分页；详情展示图片画廊、物品描述、发布者信息、认领状态与认领入口。
- **认领申请与交接**：
  - 对公示中的他人信息提交认领申请，填写归属证明（10–1000 字）与联系电话。
  - 发布者审核：通过后信息进入“交接中（RESERVED）”，同一信息下其他待审核申请自动驳回并通知；驳回必须填写备注。
  - 申请人可在待审核/待交接阶段撤销申请；交接中撤销后信息自动恢复公示。
  - 双方线下交接后，由发布者在认领中心确认归还，认领与信息同时变为“已完成（COMPLETED）”。
- **站内通知**：认领提交、审核通过/驳回、认领撤销、物品归还完成、信息审核通过/驳回、管理员下架等事件均产生站内通知，支持未读角标、单条已读与全部已读。
- **首页**：品牌 Hero（右侧公示卡片）、综合查询面板、失物高发地点 Top 6、最新寻物与招领；已移除说明文字、统计数字、热门分类、下方流程/特色区块，保持简洁的课程作品风格。

### 2.2 管理端

- **审核首页**：管理员登录后默认进入，先展示待审核信息（可直接通过/驳回并填写驳回原因），下方展示信息大厅当前公示内容。
- **用户管理**：分页搜索（用户名/姓名/手机/学号/专业）、新增、编辑、重置密码、启用/禁用、删除账号；包含管理员自我保护（不可禁用、降级或删除当前登录管理员）；存在发布信息或认领记录的用户不可删除，可先禁用账号。
- **分类管理**：物品分类增删改查、启用/停用、排序；被信息引用的分类不可删除，只能停用。
- **地点管理**：校园地点（名称、所属区域、排序、状态）维护；被信息引用的地点不可删除。
- **信息管理**：按关键词/状态/类型/分类筛选全部信息；审核通过/驳回（驳回必填备注）；违规下架（可填写原因，已交接中的信息同步取消已通过认领并通知双方）；无认领记录的信息可删除。
- **认领记录**：按信息、状态、关键词查询全部认领申请及审核/交接记录，查看归属证明与双方联系方式。

### 2.3 核心状态机

**信息状态（`item_post.status`）**

```text
PENDING_REVIEW ──审核通过──> PUBLISHED ──认领通过──> RESERVED ──确认归还──> COMPLETED
      │                        │
      ├─审核驳回──> REJECTED    └─发布者下架/管理员违规下架──> OFF_SHELF
      │                │                                      │
      └──编辑后重新提交审核──> PENDING_REVIEW <──编辑后重新提交审核──┘
```

- 公示中的信息被发布者编辑时**保持 PUBLISHED 并立即生效**。
- 发布者自行下架（无管理员备注）可重新公示；管理员下架（带审核备注）需编辑后重新提交审核。
- 交接中信息被申请人撤销时回到 PUBLISHED；被管理员违规下架时，已通过认领同步变为 CANCELLED。

**认领状态（`claim_application.status`）**

```text
PENDING ──通过──> APPROVED ──发布者确认归还──> COMPLETED
   │                │
   ├─驳回──> REJECTED
   └─撤销──> CANCELLED <──撤销（待交接时撤销，信息恢复公示）
```

### 2.4 业务规则摘要

| 编号 | 规则 |
| --- | --- |
| BR-01 | 信息发布后必须经管理员审核通过才可公示；待审核/驳回/已下架信息不出现在公开列表与详情。 |
| BR-02 | 分类、地点由管理员统一维护；停用的分类/地点不可用于新发布或编辑信息。 |
| BR-03 | 丢失/拾获时间不得晚于当前时间（允许 5 分钟时钟偏差）。 |
| BR-04 | 同一用户不能对自己发布的信息提交认领；同一用户对同一信息同时只能有一条待审核/待交接申请。 |
| BR-05 | 同一信息仅允许一条 APPROVED 认领；通过一条时其余 PENDING 申请自动驳回并通知。 |
| BR-06 | 交接由发布者确认完成；确认后信息与认领同时变为 COMPLETED，公开详情仍可查看。 |
| BR-07 | 归属证明为 10–1000 字文本 + 11 位手机号；认领详情仅申请人、发布者与管理员可见，无关用户返回 404。 |
| BR-08 | 已有认领记录的信息不可删除（发布者与管理员均受限），可下架处理。 |
| BR-09 | 管理员违规下架 RESERVED 信息时，同步取消已通过认领并通知申请人与发布者。 |
| BR-10 | 上传图片仅支持 JPG/PNG/GIF/WEBP，单张 ≤ 5MB、最多 5 张，按文件魔数识别真实格式；种子数据仅保留管理员与示例用户 2 个账号及两条带用户真实实拍图的公示信息（实验室619小米充电宝、教室621 OPPO 蓝牙耳机），不预置其它信息、认领与通知；新发布信息未上传图片时显示统一占位。 |
| BR-11 | 通知为站内通知；用户被禁用后无法登录，已签发 JWT 立即失效。 |
| BR-12 | 招领成功率 = 已完成信息数 ÷（公示中 + 交接中 + 已完成信息数）× 100%，保留两位小数。 |

---

## 3. 技术栈与实际版本

| 层次 | 技术选型 | 实际版本 / 说明 |
| --- | --- | --- |
| 后端语言 | Java | JDK 17（`C:\Java\jdk-17`，17.0.14） |
| 后端框架 | Spring Boot | 3.3.4（Web / Security / Validation） |
| 持久层 | MyBatis Spring Boot Starter | 3.0.3，XML Mapper + 下划线转驼峰 |
| 数据库 | MySQL | 8.0.43（InnoDB，utf8mb4） |
| 认证 | JJWT | 0.12.6（HS256，无状态 JWT） |
| 接口文档 | Springdoc OpenAPI | 2.6.0（`/swagger-ui.html`、`/v3/api-docs`） |
| 构建 | Maven | 4.0.0-rc-5，产物 `campus-lost-found-backend-1.0.0.jar` |
| 前端框架 | Vue 3 | 3.5.13（`<script setup>` 组合式 API） |
| 路由 / 状态 | Vue Router 4 / Pinia 2 | 4.4.5 / 2.2.6 |
| UI 组件 | Element Plus | 2.8.8 + `@element-plus/icons-vue` 2.3.1 |
| 图表 | ECharts | 5.5.1（管理端看板） |
| HTTP | Axios | 1.7.9，统一拦截器 |
| 构建工具 | Vite | 5.4.x |
| 测试 | JUnit 5 + Mockito + Spring Boot Test + MockMvc | 单元测试 + 真实 MySQL 集成测试 + 并发测试 |

---

## 4. 系统架构

```mermaid
flowchart LR
    subgraph Browser["浏览器"]
        U["用户端 Vue 3 SPA<br/>首页 / 信息大厅 / 发布 / 认领 / 通知 / 个人中心"]
        A["管理端 Vue 3 SPA<br/>审核首页 / 数据看板 / 用户 / 分类 / 地点 / 信息 / 认领"]
    end

    subgraph Frontend["frontend (Vite dev / Nginx 静态资源)"]
        V["Vue Router + Pinia + Element Plus + ECharts"]
        AX["Axios 拦截器<br/>Bearer Token / 统一错误提示 / 401 跳转"]
    end

    subgraph Backend["backend (Spring Boot 3.3.4 :8080)"]
        SEC["Spring Security + JWT 过滤器<br/>无状态鉴权 / ROLE_ADMIN"]
        C["Controller 层<br/>Auth / User / Post / Claim / Notification / File / Admin"]
        S["Service 层<br/>业务校验 / 状态机 / 事务与悲观锁"]
        M["Mapper 层 (MyBatis XML)"]
        FS["本地图片存储<br/>/uploads/images/**"]
    end

    subgraph Data["数据与存储"]
        DB[("MySQL 8.0 :13307<br/>campus_lost_found")]
        UP[("backend/uploads<br/>用户上传图片")]
    end

    U --> V
    A --> V
    V --> AX
    AX -->|"HTTP /api/** (JSON)"| SEC
    SEC --> C
    C --> S
    S --> M
    M --> DB
    S --> FS
    FS --> UP
    AX -->|"GET /uploads/**"| FS
```

### 分层职责

- **Controller**：参数校验（Jakarta Validation）、获取当前登录用户、统一包装 `ApiResponse<T>`；管理端控制器使用 `@PreAuthorize("hasRole('ADMIN')")`。
- **Service**：业务规则、状态流转、事务边界、并发控制（`SELECT ... FOR UPDATE` 行锁 + 条件更新）、站内通知写入。
- **Mapper**：MyBatis XML 编写动态查询、关联查询与条件状态更新；实体与 DTO 分离。
- **安全**：`JwtAuthenticationFilter` 每次请求解析 JWT 后从数据库校验用户存在且启用，再写入 `SecurityContext`；未认证返回统一 JSON 401，越权返回统一 JSON 403。
- **统一响应**：`{ code, message, data }`；分页数据 `{ records, total, page, size, pages }`；异常由 `GlobalExceptionHandler` 统一转换为对应 HTTP 状态与提示。
- **前端**：用户端与管理端共用组件与样式体系，通过路由 `meta.requiresAuth / requiresAdmin` 隔离；`auth` 与 `notification` 两个 Pinia Store 管理会话与未读角标。
- **请求监控与启动**：`RequestFlowLogFilter` 记录 `/api/**` 请求方法、路径、响应状态、耗时与当前登录用户，结合 MyBatis DEBUG 日志输出到控制台；`启动器.bat` + `scripts/demo-ui.ps1` + `launcher.ps1` 负责启动前清理旧进程、动态选择端口、构建缺失依赖并启动 MySQL/后端/前端，`scripts/monitor.ps1` 独立窗口实时展示后端数据流。默认端口 MySQL `13307`、后端 `8080`、前端 `5173`。

---

## 5. 数据库设计（7 张表）

```mermaid
erDiagram
    SYS_USER ||--o{ ITEM_POST : publishes
    SYS_USER ||--o{ CLAIM_APPLICATION : applies
    SYS_USER ||--o{ NOTIFICATION : receives
    CATEGORY ||--o{ ITEM_POST : classifies
    CAMPUS_LOCATION ||--o{ ITEM_POST : locates
    ITEM_POST ||--o{ ITEM_IMAGE : has
    ITEM_POST ||--o{ CLAIM_APPLICATION : receives

    SYS_USER {
        bigint id PK
        varchar username UK
        varchar password
        varchar real_name
        varchar phone
        varchar gender
        varchar grade
        varchar major
        varchar class_name
        varchar student_no
        varchar role
        tinyint status
    }
    CATEGORY {
        bigint id PK
        varchar name UK
        int sort_order
        tinyint status
    }
    CAMPUS_LOCATION {
        bigint id PK
        varchar name UK
        varchar area
        int sort_order
        tinyint status
    }
    ITEM_POST {
        bigint id PK
        varchar post_type
        varchar title
        text description
        bigint category_id FK
        bigint location_id FK
        varchar place_detail
        datetime event_time
        bigint publisher_id FK
        varchar cover_image
        varchar status
        varchar audit_remark
        int view_count
    }
    ITEM_IMAGE {
        bigint id PK
        bigint post_id FK
        varchar image_url
        int sort_order
    }
    CLAIM_APPLICATION {
        bigint id PK
        varchar claim_no UK
        bigint post_id FK
        bigint claimant_id FK
        bigint publisher_id FK
        varchar proof_description
        varchar contact_phone
        varchar status
        varchar review_remark
        datetime reviewed_at
        datetime cancelled_at
        datetime handover_time
        varchar handover_remark
    }
    NOTIFICATION {
        bigint id PK
        bigint user_id FK
        varchar type
        varchar title
        varchar content
        varchar related_type
        bigint related_id
        tinyint is_read
    }
```

| 表名 | 说明 | 关键约束 / 索引 |
| --- | --- | --- |
| `sys_user` | 用户（含学籍信息与角色） | `username` 唯一；`role/status` 检查约束；`(role,status)` 索引 |
| `category` | 物品分类 | `name` 唯一；`status`、`sort_order` 检查约束 |
| `campus_location` | 校园地点 | `name` 唯一；`area` 索引；`status`、`sort_order` 检查约束 |
| `item_post` | 寻物启事 / 失物招领信息 | 外键关联分类/地点/发布者；状态与类型检查约束；`(status,post_type)`、分类/地点/发布者/时间等索引 |
| `item_image` | 信息图片（最多 5 张） | `post_id` 外键 `ON DELETE CASCADE` |
| `claim_application` | 认领申请 | `claim_no` 唯一；`claimant_id <> publisher_id` 检查约束；防止自认领 |
| `notification` | 站内通知 | `user_id` 外键；`(user_id,is_read,created_at)` 索引 |

### 种子数据（`database/seed.sql`）

- 用户 2 个：`admin`（管理员）、示例账号 `1145141919810`（孟鑫杰）。
- 分类 7 个：证件卡片、电子产品、书籍资料、钥匙锁具、雨伞水杯、衣物配饰、其他物品。
- 校园地点 12 个：图书馆、第一教学楼、第二教学楼、第一食堂、第二食堂、东区宿舍、西区宿舍、体育馆、操场、校园快递驿站、实验室619、教室621。
- 信息 2 条：均为用户本人上传的带实拍图失物招领（`实验室619倒数第三排捡到小米充电宝`、`教室621窗台上捡到 OPPO 蓝牙耳机`），图片保存在 `backend/src/main/resources/static/uploads/images/` 并随 jar 打包；其余演示信息已删除，由用户发布产生。
- 认领申请与站内通知默认不预置，由发布、认领等实际操作产生。
- 时间字段基于 `DATE_SUB(NOW(), INTERVAL ...)` 生成。

---

## 6. 项目目录结构

```text
se-train-ticket/                      # 本地目录名沿用，远程仓库为 se-campus-lost-found
├── backend/                          # Spring Boot 后端
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/campuslostfound/
│       │   │   ├── CampusLostFoundApplication.java
│       │   │   ├── common/           # ApiResponse / PageResult / BusinessException / 全局异常
│       │   │   ├── config/           # Security / Web / OpenAPI 配置 / RequestFlowLogFilter
│       │   │   ├── controller/       # 用户端与管理端控制器（17 个）
│       │   │   ├── dto/              # 请求/响应 DTO 与查询对象
│       │   │   ├── entity/           # 7 张表对应实体
│       │   │   ├── enums/            # PostType / PostStatus / ClaimStatus / UserRole
│       │   │   ├── mapper/           # MyBatis Mapper 接口
│       │   │   ├── security/         # JwtTokenProvider / JwtAuthenticationFilter / 401/403 处理器
│       │   │   └── service/          # Auth/User/Category/Location/Post/Claim/Notification/FileStorage/Dashboard
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-local.yml.example
│       │       └── mapper/*.xml      # MyBatis XML
│       │   └── static/uploads/images/ # 种子实拍图（小米充电宝、OPPO 蓝牙耳机）
│       └── test/
│           ├── java/com/campuslostfound/unit/         # 4 个单元测试类（24 项）
│           ├── java/com/campuslostfound/integration/  # 6 个集成/并发测试类（26 项）
│           └── resources/application-test.yml         # 测试库配置（不提交真实密码）
├── frontend/                         # Vue 3 前端
│   ├── index.html
│   ├── vite.config.js                # /api、/uploads 代理到 8080
│   └── src/
│       ├── api/                      # Axios 实例与接口封装
│       ├── components/               # BrandLogo / AuthShell / PostCard / StatusBadge
│       ├── constants/                # 状态与类型字典（不含预置图片）
│       ├── layouts/                  # UserLayout / AdminLayout
│       ├── router/                   # 路由与鉴权守卫
│       ├── stores/                   # auth / notification
│       ├── styles/                   # 全站设计体系
│       ├── utils/                    # 日期/文本格式化
│       └── views/                    # 用户端 10 页 + 管理端 7 页
├── database/
│   ├── schema.sql                    # 7 张表结构与约束
│   ├── seed.sql                      # 种子业务数据
│   └── create-app-user.sql.example   # 最小权限应用账号创建示例
├── scripts/
│   ├── init-test-db.ps1              # 重置测试库 campus_lost_found_test（ASCII-only）
│   ├── launcher.ps1                  # 启动器辅助（清理旧进程/watchdog/端口探测）
│   ├── demo-ui.ps1                   # 中文交互菜单（PowerShell，UTF-8 BOM）
│   ├── monitor.ps1                   # 后端数据流监控窗口脚本（UTF-8 BOM）
│   └── smoke-test.ps1                # 133 项端到端接口冒烟（ASCII-only）
├── 启动器.bat                        # Windows 一键启动入口（GBK/CP936，调用 demo-ui.ps1）
├── docs/                             # 8 份 Markdown 课程设计文档 + 17 张截图
│   └── course-design/                # 按学校模板整理的 Word 文档（任务书、设计方案、小结、报告）与交付清单
├── .local/                           # 本地 MySQL 数据/日志/PID/上传目录（已忽略）
├── .gitignore
├── README.md
├── environment.txt
└── Updatelog.md
```

---

## 7. 快速开始

### 7.1 环境要求

- JDK 17、Maven 3.9+ / 4.x
- Node.js 18+（实测 v24.11.0）与 npm
- MySQL 8.0+（本项目本地实例使用端口 `13307`，可用已有 3306 实例但需同步修改配置）
- 操作系统：Windows 11 已验证，Linux/macOS 可按相同步骤运行

### 7.2 一键启动（推荐，Windows）

直接双击根目录的 **`启动器.bat`**，或在命令行执行：

```bat
启动器.bat
```

启动器会自动完成：

1. 清理本项目上次遗留的 MySQL、后端 Java、前端 Vite 与监控窗口进程（不会动其他项目进程）；
2. 检测端口占用：MySQL 默认 `13307`（占用则自动换 `13308~13350`），后端默认 `8080`（`8081~8099`），前端默认 `5173`（`5174~5199`）；
3. 自动构建缺失的后端 jar / 前端依赖；
4. 启动 MySQL、后端（动态注入数据库端口并开启 SQL DEBUG 日志）、前端（动态注入接口代理端口），打开浏览器，并新开“后端数据流监控”终端窗口实时显示 API 请求/响应与 SQL 执行日志；
5. 控制台进入数字菜单：`[1]退出系统`、`[2]重启系统`、`[3]重置演示数据`、`[4]打开日志`。菜单顶部“量寻失物招领 运行中”会直接显示前端、后端、MySQL 的实时运行状态（运行中/未运行）；选择退出或关闭控制台窗口会停止全部服务并释放端口。

> `启动器.bat` 使用 GBK（CP936）编码 + CRLF 换行与 `chcp 936`，中文提示在 Windows 10/11 的 `cmd.exe` 中正常显示；如遇端口被其他程序占用会自动切换，无需手动修改配置。退出时若异常残留，下次启动会自动清理。

### 7.3 初始化数据库

```powershell
# 1) 执行结构与种子数据（数据库名 campus_lost_found，账号密码见本地配置）
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
& $mysql --host=127.0.0.1 --port=13307 --user=root --default-character-set=utf8mb4 `
  --execute="source D:/se-kcsj/se-train-ticket/database/schema.sql"
& $mysql --host=127.0.0.1 --port=13307 --user=root --default-character-set=utf8mb4 `
  --execute="source D:/se-kcsj/se-train-ticket/database/seed.sql"
```

> 应用账号 `lostfound_app` 需具备 `campus_lost_found` 与 `campus_lost_found_test` 权限；可参考 `database/create-app-user.sql.example` 创建最小权限账号。请将实际密码只写入未提交的 `backend/src/main/resources/application-local.yml`。

### 7.4 配置后端本地参数

```powershell
cd backend\src\main\resources
Copy-Item application-local.yml.example application-local.yml
```

编辑 `application-local.yml`（**已加入 `.gitignore`，不要提交**）：

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:13307/campus_lost_found?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: lostfound_app
    password: 你的本地数据库密码

app:
  jwt:
    secret: 至少32字节的随机字符串（可用 openssl rand -base64 48 生成）
```

### 7.5 手动启动后端

```powershell
$env:JAVA_HOME = 'C:\Java\jdk-17'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd backend
mvn -B clean package
java -jar target/campus-lost-found-backend-1.0.0.jar --spring.profiles.active=local
```

- 健康检查：<http://localhost:8080/api/health> 返回 `{"code":200,"data":{"status":"UP","service":"campus-lost-found-backend",...}}`
- Swagger UI：<http://localhost:8080/swagger-ui.html>
- 上传目录：默认 `./uploads`（相对后端启动目录），通过 `/uploads/**` 映射访问；测试环境使用 `.local/test-uploads`。

### 7.6 手动启动前端

```powershell
cd frontend
npm install
npm run dev
```

访问 <http://localhost:5173>。生产构建：

```powershell
npm run build      # 产物在 frontend/dist
```

### 7.7 常用脚本

```powershell
# 重置测试库 campus_lost_found_test（自动替换数据库名，生成文件在 .local/test-db）
powershell -ExecutionPolicy Bypass -File scripts/init-test-db.ps1

# 运行后端全部自动化测试（需先设置测试库密码，且测试库已初始化）
$env:TEST_DB_PASSWORD = '你的lostfound_app密码'
cd backend
mvn -B test

# 对运行中的后端执行业务库端到端冒烟（会写入测试数据，跑完后可重新执行 schema/seed 恢复）
powershell -ExecutionPolicy Bypass -File scripts/smoke-test.ps1
```

---

## 8. 测试与验证结果

### 8.1 自动化测试（50 项全部通过）

| 测试类 | 类型 | 项数 | 覆盖内容 |
| --- | --- | --- | --- |
| `JwtTokenProviderTest` | 单元 | 5 | 令牌生成/校验/解析、篡改拒绝、异密钥拒绝、空/畸形令牌、短密钥启动失败 |
| `PostServiceTest` | 单元 | 7 | 日期范围/排序校验、非公开详情 404、交接中/已完成不可编辑、驳回必填备注、未来时间拒绝、管理员下架不可直接重新公示 |
| `ClaimServiceTest` | 单元 | 7 | 不可认领自己信息、重复申请 409、非公示不可认领、驳回必填备注、仅待交接可确认归还、无关用户 404、已撤销不可再撤销 |
| `FileStorageServiceTest` | 单元 | 5 | PNG/JPG/GIF/WEBP 魔数识别、伪造图片拒绝、空文件、超 5MB、URL 与落盘校验 |
| `AuthSecurityIntegrationTest` | 集成 | 5 | 示例账号登录与学籍字段（无邮箱）、注册/资料/改密、禁用用户与令牌失效、401/403 权限矩阵、管理端用户管理（含删除账号）与自我保护 |
| `PostQueryIntegrationTest` | 集成 | 4 | 公开查询仅返回公示信息、详情浏览量、关键词/类型/分类/地点/日期/排序/分页、非法参数 400、非公开信息隐藏 |
| `PostLifecycleIntegrationTest` | 集成 | 5 | 发布→审核→通知、**公示中直接编辑换图**、驳回编辑重提、下架重公示、下架关闭待审核认领、管理员下架交接中信息取消认领、图片上传校验 |
| `ClaimLifecycleIntegrationTest` | 集成 | 4 | 认领全闭环、自动驳回其他待审核申请、驳回/撤销/重新申请、交接中撤销恢复公示、管理端认领查询 |
| `AdminManagementIntegrationTest` | 集成 | 4 | 分类/地点 CRUD、重名与引用保护、停用不可发布、看板统计口径与成功率、信息筛选/删除/下架通知、权限隔离 |
| `ConcurrencyIntegrationTest` | 集成并发 | 4 | 并发重复认领仅 1 条成功；并发审核同一信息仅 1 条通过；完成 vs 撤销竞态二选一且状态一致；管理员下架 vs 通过竞态无残留待交接认领 |
| **合计** | | **50** | `Tests run: 50, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS` |

集成测试使用 `@SpringBootTest + MockMvc + @ActiveProfiles("test")`，连接真实 MySQL 测试库 `campus_lost_found_test`，经过完整 Spring Security 过滤链；并发测试通过 `CountDownLatch` 同步多线程同时发起请求，验证 MySQL 行锁与事务一致性。

### 8.2 端到端接口冒烟（133 项全部通过）

`scripts/smoke-test.ps1` 针对运行中的后端与干净种子业务库执行 **133 项**检查，覆盖：健康检查、公开查询与全部筛选/排序/分页/非法参数、两张种子实拍图列表展示与图片 URL 可直接访问、认证与权限、注册/资料/改密、发布→审核→驳回→编辑→公示中编辑并上传真实图片→下架/重新公示/管理员下架、认领全闭环与驳回/撤销、通知已读/全部已读、管理端看板与用户（含新增/编辑/重置密码/禁用/删除账号）/分类/地点/信息/认领管理。实际结果：**Passed: 133, Failed: 0**。

### 8.3 浏览器系统联调

使用 Chromium 对最终版本逐页验证并保存 17 张截图（`docs/screenshots/`）：

- 用户端：首页（精简 Hero + 综合查询 + 高发地点 + 最新信息）、登录（居中表单卡片，示例账号一键填充）、注册（居中表单卡片）、信息大厅（两条种子实拍图卡片）、信息详情（实验室619小米充电宝实拍图）、发布信息、我的发布（含“编辑 / 换图”入口）、认领中心、消息通知、个人中心（完整演示资料，无邮箱字段）。
- 管理端：审核首页（登录后默认进入，待审核信息 + 信息大厅）、数据看板（指标卡 + ECharts 趋势/分类分布）、用户管理（姓名/学籍信息列，删除账号）、信息管理（含两张实拍图缩略图）、认领记录、分类管理、地点管理（12 个地点）。
- 联调结论：各页面数据加载正常、无控制台错误；示例账号 `1145141919810 / 123456` 登录成功，个人中心与管理员用户页均正确展示学籍信息（无邮箱字段）；页面已移除底部页脚。

---

## 9. 界面预览

| 用户端首页 | 信息大厅 |
| --- | --- |
| ![首页](docs/screenshots/home.jpg) | ![信息大厅](docs/screenshots/posts.jpg) |

| 信息详情（实拍图） | 发布信息 |
| --- | --- |
| ![信息详情](docs/screenshots/post-detail.jpg) | ![发布信息](docs/screenshots/publish.jpg) |

| 我的发布（可编辑换图） | 认领中心 |
| --- | --- |
| ![我的发布](docs/screenshots/my-posts.jpg) | ![认领中心](docs/screenshots/claims.jpg) |

| 登录（示例账号） | 个人中心 |
| --- | --- |
| ![登录](docs/screenshots/login.jpg) | ![个人中心](docs/screenshots/profile.jpg) |

| 管理端审核首页 | 管理端数据看板 |
| --- | --- |
| ![审核首页](docs/screenshots/admin-home.jpg) | ![数据看板](docs/screenshots/admin-dashboard.jpg) |

> 其余截图：`register.jpg`、`notifications.jpg`、`admin-users.jpg`、`admin-claims.jpg`、`admin-categories.jpg`、`admin-locations.jpg`、`admin-posts.jpg`。

---

## 10. 文档索引

| 文档 | 内容 |
| --- | --- |
| [docs/01-需求规格说明书.md](docs/01-需求规格说明书.md) | 可行性分析、角色与用例、功能需求、业务规则、数据流图、非功能需求、验收标准 |
| [docs/02-系统设计说明书.md](docs/02-系统设计说明书.md) | 技术选型、总体架构、模块划分、安全设计、并发与一致性设计、部署架构 |
| [docs/03-详细设计说明书.md](docs/03-详细设计说明书.md) | 类图、状态机、核心流程图与顺序图、关键算法、前端页面与路由设计 |
| [docs/04-数据库设计说明书.md](docs/04-数据库设计说明书.md) | E-R 图、7 张表数据字典、约束与索引、状态枚举、种子数据与校验 SQL |
| [docs/05-接口设计文档.md](docs/05-接口设计文档.md) | 通用约定、接口总览、请求/响应示例、错误码、调用示例 |
| [docs/06-测试报告.md](docs/06-测试报告.md) | 测试环境、50 项自动化测试、并发专项、133 项冒烟、浏览器联调、缺陷与修复、已知限制 |
| [docs/07-部署与运行指南.md](docs/07-部署与运行指南.md) | 数据库/后端/前端部署、本地与 Nginx 生产配置、测试运行、常见问题排查 |
| [docs/08-课程设计报告.md](docs/08-课程设计报告.md) | 课程设计报告正文（摘要、需求、设计、实现、测试、总结、参考资料） |
| [docs/course-design/README.md](docs/course-design/README.md) | 课程设计 Word 文档与交付清单、基本信息、组员分工 |
| [docs/course-design/02课程设计任务书.docx](docs/course-design/02课程设计任务书.docx) | 按学校模板更新的课程设计任务书（Word，正式一页仅含题目/内容要求/实现技术，下方要求另起一页） |
| [docs/course-design/03课程设计方案.docx](docs/course-design/03课程设计方案.docx) | 按学校模板更新的课程设计方案（Word，含 7 张表、核心业务、测试与 4 人组分工表） |
| [docs/course-design/07课程设计小结.doc](docs/course-design/07课程设计小结.doc) / [.docx](docs/course-design/07课程设计小结.docx) | 课程设计小结（Word，含组员实际分工表、已实现功能、实现技术步骤、测试与其他补充） |
| [docs/course-design/08课程设计报告.doc](docs/course-design/08课程设计报告.doc) / [.docx](docs/course-design/08课程设计报告.docx) | 课程设计报告（Word，含封面、目录、7 章正文、数据流图/数据字典/测试用例与 10 张界面截图） |
| [docs/screenshots/](docs/screenshots/) | 17 张最终界面截图（首页、登录、注册、信息大厅、详情、发布、我的发布、认领、通知、个人中心、审核首页、用户/信息/看板/分类/地点/认领管理） |

其他根目录文件：

- [`environment.txt`](environment.txt)：本机已验证环境、项目独立 MySQL 实例、启动/停止/测试命令与注意事项。
- [`Updatelog.md`](Updatelog.md)：按时间记录的实际开发过程、选题调整、关键决策、验证结果与问题修复。

---

## 11. 范围说明与已知限制

- 本系统为课程设计与校园公益原型，不接入真实支付、短信、邮件或第三方地图定位；通知均为站内通知。
- 图片存储在本地磁盘 `uploads/` 目录，由后端静态资源映射提供访问；生产环境建议替换为对象存储并配置 HTTPS 与备份。
- 种子数据仅内置用户提供的两张真实实拍图（`seed-xiaomi-powerbank-619.jpg`、`seed-oppo-earbuds-621.jpg`，位于 `backend/src/main/resources/static/uploads/images/`，打包进 jar 并映射到 `/uploads/images/**`）；其余信息未上传图片时展示统一的渐变色占位区域，发布者可在“我的发布 → 编辑 / 换图”中为公示中信息补充真实图片。
- 管理员下架、驳回等审核操作会写入审核备注并通知发布者；被管理员下架的信息需发布者编辑修改后重新提交审核。
- 系统不提供电子邮箱字段；如后续需要找回密码功能，可扩展短信或校园统一身份认证。
- 仓库中不包含真实数据库密码、JWT 密钥或本地配置；`application-local.yml`、`.local/`、`.env` 均被 `.gitignore` 忽略。

---

## 12. 仓库信息

| 项目 | 内容 |
| --- | --- |
| 系统名称 | 量寻失物招领（校园失物招领系统） |
| 远程仓库 | <https://github.com/MengXJ0410/se-campus-lost-found> |
| 主要分支 | `main` |
| 后端入口 | `backend/src/main/java/com/campuslostfound/CampusLostFoundApplication.java` |
| 前端入口 | `frontend/src/main.js` |
| 数据库脚本 | `database/schema.sql`、`database/seed.sql` |
| 测试脚本 | `scripts/init-test-db.ps1`、`scripts/smoke-test.ps1` |
| 课程设计 Word 文档 | `docs/course-design/02课程设计任务书.docx`、`03课程设计方案.docx`、`07课程设计小结.doc/.docx`、`08课程设计报告.doc/.docx`（副本同步自 `D:\se-kcsj\Docs\`） |
