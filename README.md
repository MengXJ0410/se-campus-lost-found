# 软件工程课程设计——车票预订系统

### 车票预订系统（Train Ticket Reservation System · 轨行票务 RailGo）

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.4-6DB33F)
![MyBatis](https://img.shields.io/badge/MyBatis-3.0.3-2C2C2C)
![Vue](https://img.shields.io/badge/Vue-3.5-42B883)
![Element Plus](https://img.shields.io/badge/Element%20Plus-2.8-409EFF)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1)
![Status](https://img.shields.io/badge/Status-Completed-success)

## 1. 项目简介

本项目为中国计量大学信息工程学院 2026—2027 学年第 1 学期《软件工程》课程设计项目。

项目设计并实现了一个完整、可运行的车票预订系统：用户可以在线查询车票、预订并模拟支付、管理个人订单、申请退票与模拟退款；管理员可以维护用户、车站、列车与席别模板、发车计划、票价与库存，查询订单并查看业务数据统计看板。系统使用本地模拟数据，不接入真实铁路服务与支付平台。

系统采用 B/S 架构、前后端分离与单体应用模式，后端使用 Java 17 + Spring Boot 3.3 + MyBatis + Spring Security + JWT，前端使用 Vue 3 + Element Plus + Vue Router + Pinia + Axios + Vite，数据库使用 MySQL 8.0。项目按照软件工程流程完成了需求分析、系统设计、数据库设计、编码实现、前后端联调、测试与文档整理，并通过 JUnit 5 自动化测试与实际浏览器联调验证。

## 2. 功能概览

### 2.1 用户端
- 用户注册、登录（JWT）、退出登录；
- 个人信息查看与修改、修改密码；
- 车票综合查询：出发站、到达站、乘车日期、列车类型、价格区间、排序（出发时间/历时/最低价）与分页；
- 车票预订：每单 1–4 位乘车人，身份证号格式与同单去重校验，实时余票与票价快照；
- 模拟支付：支付宝/微信支付/银行卡（均为模拟），30 分钟支付倒计时，超时自动取消并释放库存；
- 个人订单：状态筛选、关键词搜索、订单详情、取消待支付订单；
- 退票与模拟退款：退票预览、阶梯手续费（5% / 10% / 20% / 不可退）、模拟原路退款、防止重复退票。

### 2.2 管理端
- 数据看板：核心指标卡、近 7 天订单趋势、已售车型分布、热门线路 Top 5；
- 用户管理：查询、新增、编辑、启用/禁用、重置密码、管理员自我保护；
- 车站管理：查询、新增、编辑、删除（被引用保护）；
- 列车管理：车次、时刻、区间、到达日偏移与席别模板（票价/默认库存）配置；
- 发车计划：按日期/车次/状态查询、新建计划（复制席别模板）、停售/恢复/停运、删除保护；
- 票价与库存：查看定员/占用/可售余票，调整票价与定员并自动重算可用库存；
- 订单管理：多条件查询、订单详情抽屉、取消待支付订单并释放库存。

### 2.3 核心业务保障
- **防超售**：库存行 `SELECT ... FOR UPDATE` + 条件扣减 `UPDATE ... WHERE available_stock >= quantity`，失败整体回滚；
- **订单状态机**：`PENDING_PAYMENT → PAID → REFUNDED` 或 `PENDING_PAYMENT → CANCELLED`，所有迁移使用带原状态条件的 UPDATE；
- **防重复退票**：退票采用条件更新 + `refund_record.order_id` 唯一约束 + 库存仅恢复一次；
- **超时自动取消**：定时任务每 15 秒扫描超时待支付订单，每单使用独立事务取消并恢复库存；
- **库存账实一致**：管理端调整定员时在 `READ_COMMITTED` 事务中锁定库存行，按“定员 − 有效订单占用”自动计算可用库存；
- **权限控制**：`/api/admin/**` 仅管理员可访问；禁用用户的旧 JWT 立即失效；他人订单统一返回 404。

## 3. 技术栈（实际版本）

| 层次 | 技术 | 版本 | 用途 |
| --- | --- | --- | --- |
| 后端语言 | Java | 17（本机 17.0.14） | 编译与运行 |
| 后端框架 | Spring Boot | 3.3.4 | Spring MVC、事务、定时任务、统一配置 |
| 持久层 | MyBatis Spring Boot Starter | 3.0.3 | XML 映射与参数绑定 |
| 安全 | Spring Security / JJWT | 6.1.x / 0.12.6 | 无状态认证、RBAC、HS256 JWT |
| 接口文档 | Springdoc OpenAPI | 2.6.0 | Swagger UI 与 OpenAPI JSON |
| 数据库 | MySQL（InnoDB） | 8.0.43 | 业务数据持久化 |
| 构建 | Maven | 4.0.0-rc-5（兼容 3.9+） | 依赖管理与打包 |
| 前端框架 | Vue | 3.5.x | Composition API + `<script setup>` |
| UI 组件 | Element Plus + Icons | 2.8.x / 2.3.x | 组件库与图标，配合自定义设计体系 |
| 路由/状态/请求 | Vue Router / Pinia / Axios | 4.4.x / 2.2.x / 1.7.x | 页面路由与守卫、认证状态、HTTP 拦截 |
| 图表/构建 | ECharts / Vite | 5.5.x / 5.4.21 | 管理端看板图表、前端开发与打包 |
| 测试 | JUnit 5 + Mockito + MockMvc | Spring Boot 管理版本 | 单元测试与真实 MySQL 接口集成测试 |

## 4. 系统架构

```mermaid
flowchart LR
    B["浏览器<br/>Vue 3 SPA（用户端 + 管理端）"]
    subgraph BE["Spring Boot 单体应用（8080）"]
        SEC["Spring Security 过滤链<br/>JWT 认证 + 角色控制"]
        C["Controller 控制层"]
        S["Service 业务逻辑层"]
        M["Mapper 数据访问层（MyBatis XML）"]
        T["OrderExpiryTask 定时任务"]
        SEC --> C --> S --> M
        T --> S
    end
    DB[("MySQL 8.0<br/>se_train_ticket")]
    B -->|"RESTful API / JSON / Bearer JWT"| SEC
    M -->|"JDBC"| DB
```

- **Controller**：接收请求、`@Valid` 参数校验、权限注解、统一响应包装；
- **Service**：业务规则、事务边界、库存与订单状态迁移、退款计算、统计聚合；
- **Mapper**：MyBatis XML 参数化 SQL、动态查询、库存条件更新、统计聚合；
- **Security**：`JwtAuthenticationFilter` 解析令牌并加载最新用户状态；401/403 返回统一 JSON；
- **Frontend**：Axios 拦截器注入令牌与统一错误处理；Pinia 持久化登录态；路由守卫控制登录/管理员页面访问。

## 5. 数据库设计

数据库共 9 张表，完整字段、约束、索引与 E-R 图见 [`docs/04-数据库设计说明书.md`](docs/04-数据库设计说明书.md)。

| 数据表 | 说明 |
| --- | --- |
| `sys_user` | 用户信息（BCrypt 密码、角色 USER/ADMIN、启用状态） |
| `station` | 车站信息（代码、名称、城市、省份、状态） |
| `train` | 列车模板（车次、类型、始发/终到站、时刻、到达日偏移、历时） |
| `train_seat` | 列车席别模板（席别、基准票价、默认库存） |
| `train_schedule` | 发车计划（列车/时刻/站点快照、售票状态、计划日期时刻唯一） |
| `ticket_inventory` | 车票库存（计划×席别、票价、定员、可用库存，`0 ≤ 可用 ≤ 定员`） |
| `ticket_order` | 车票订单（订单号、票数 1–4、单价/总额快照、状态、支付/取消/退款信息） |
| `order_passenger` | 订单乘车人（同单证件唯一） |
| `refund_record` | 退票记录（退款单号唯一、`order_id` 唯一防止重复退票） |

模拟数据：5 个用户（1 管理员 + 4 普通用户）、15 个车站、16 趟列车（G/D/C/Z/T/K 六种车型）、44 条席别模板；`seed.sql` 通过 MySQL 8 递归 CTE 生成从执行当天起 14 天的 224 条发车计划与 602 条库存；另有 12 笔示例订单（覆盖待支付、已支付、已取消、已退票）与 3 条退票记录。

## 6. 项目目录结构

```text
se-train-ticket/
├── backend/                         # Spring Boot 3.3 后端工程
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/trainticket/
│       │   ├── common/              # 统一响应、分页、业务异常、全局异常处理
│       │   ├── config/              # Security、OpenAPI 配置
│       │   ├── controller/          # 用户端与管理端 REST 控制器
│       │   ├── dto/ entity/ enums/  # 请求/响应 DTO、实体、业务枚举
│       │   ├── mapper/              # MyBatis Mapper 接口
│       │   ├── security/            # JWT、认证过滤器、401/403 处理器
│       │   └── service/             # 业务服务、定时任务、视图装配
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── application-local.yml.example
│       │   └── mapper/*.xml
│       └── test/                    # 单元测试与真实 MySQL 集成测试
├── frontend/                        # Vue 3 + Vite 前端工程
│   ├── package.json / vite.config.js
│   └── src/
│       ├── api/ components/ layouts/ router/ stores/ styles/ utils/
│       └── views/                   # 用户端页面；admin/ 管理端页面
├── database/
│   ├── schema.sql                   # 建库建表脚本
│   ├── seed.sql                     # 模拟业务数据
│   └── create-app-user.sql.example  # 应用账号创建示例（占位密码）
├── docs/                            # 需求、设计、数据库、接口、测试、部署文档与截图
├── scripts/
│   ├── init-test-db.ps1             # 重置测试库 se_train_ticket_test
│   └── smoke-test.ps1               # 45 项接口冒烟测试
├── environment.txt                  # 已验证环境、项目专用 MySQL 与启动步骤
├── Updatelog.md                     # 开发过程日志
├── .gitignore
└── README.md
```

## 7. 环境要求与快速开始

### 7.1 环境要求
- JDK 17
- Maven 3.9+（本机验证 4.0.0-rc-5）
- Node.js 20+（本机 24.11.0）与 npm
- MySQL 8.0（本机 8.0.43）
- Git

本机实际验证过的软件路径、项目专用 MySQL 实例初始化/启停步骤见根目录 [`environment.txt`](environment.txt)。`environment.txt` 不包含真实密码或密钥。

### 7.2 获取项目

```bash
git clone https://github.com/MengXJ0410/se-train-ticket.git
cd se-train-ticket
```

### 7.3 初始化数据库

**方式 A：使用自己的 MySQL 8.0（3306 或任意端口）**

```bash
# 1) 使用有建库/建表权限的管理员账号初始化业务库与模拟数据
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 --execute="source database/schema.sql"
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 --execute="source database/seed.sql"

# 2) 参考 database/create-app-user.sql.example 创建最小权限应用账号（修改为强密码后执行）
#    或直接让后端使用你的 MySQL 账号（不推荐在共享环境使用 root）
```

**方式 B：项目专用 MySQL 实例（本机验证方式，端口 3307，不影响已有 3306 服务）**

按 `environment.txt` 第二节完成 `.local/mysql-data` 初始化、`.local/my-local.cnf` 配置并启动实例，然后执行：

```powershell
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
& $mysql --host=127.0.0.1 --port=3307 --user=root --default-character-set=utf8mb4 --execute="source D:/se-kcsj/se-train-ticket/database/schema.sql"
& $mysql --host=127.0.0.1 --port=3307 --user=root --default-character-set=utf8mb4 --execute="source D:/se-kcsj/se-train-ticket/database/seed.sql"
```

初始化后数据量：用户 5、车站 15、列车 16、发车计划 224、库存 602、订单 12、退票记录 3。`seed.sql` 的发车计划以执行当天为基准向后生成 14 天，若演示数据日期过期，重新执行 `schema.sql` 与 `seed.sql` 即可。

### 7.4 配置并启动后端

```powershell
cd backend
$env:JAVA_HOME = 'C:\Java\jdk-17'   # 若默认 java 不是 17

# 复制本地配置模板并填写数据库密码与至少 32 字节的 JWT 密钥
Copy-Item src\main\resources\application-local.yml.example src\main\resources\application-local.yml
# 编辑 application-local.yml：
#   spring.datasource.url / username / password  （3306 用户请把端口改为 3306）
#   app.jwt.secret                               （至少 32 字节随机字符串）

# 开发方式启动
mvn spring-boot:run

# 或打包后运行
mvn clean package -DskipTests
java -jar target\train-ticket-backend-1.0.0.jar
```

- 后端地址：`http://localhost:8080`
- 健康检查：`GET http://localhost:8080/api/health`
- Swagger UI：`http://localhost:8080/swagger-ui.html`
- `application-local.yml` 已被 `.gitignore` 忽略，**禁止提交真实数据库密码与 JWT 密钥**；未配置或密钥不足 32 字节时后端启动失败并给出明确提示。

### 7.5 启动前端

```powershell
cd frontend
npm install
npm run dev
```

- 访问 `http://localhost:5173`（Vite 已将 `/api` 代理到 `http://localhost:8080`）；
- 生产构建：`npm run build`，静态资源输出到 `frontend/dist`；
- Nginx 部署与反向代理示例见 [`docs/07-部署与运行指南.md`](docs/07-部署与运行指南.md)。

### 7.6 演示账号

| 角色 | 用户名 | 密码 | 说明 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `Admin@123` | 登录后默认进入管理后台 `/admin` |
| 普通用户 | `demo` | `User@123` | 种子数据含 3 笔订单（2 已支付、1 已退票） |
| 普通用户 | `alice`、`bob`、`charlie` | `User@123` | 用于多用户数据与权限验证 |

> 演示账号仅用于本地模拟数据，公网部署前请修改密码。

## 8. 测试与验证结果

| 测试项 | 结果 | 说明 |
| --- | --- | --- |
| 后端单元测试（JUnit 5 + Mockito） | **18 / 18 通过** | JWT 令牌 5 项、退票手续费策略 8 项、查询校验 5 项 |
| 后端接口集成测试（真实 MySQL + MockMvc） | **20 / 20 通过** | 认证权限、用户管理、车票查询、订单生命周期、管理端、并发一致性 |
| `mvn test` 合计 | **38 / 38 通过** | `BUILD SUCCESS`，0 失败/0 错误/0 跳过 |
| 接口冒烟测试 `scripts/smoke-test.ps1` | **45 / 45 通过** | 运行中服务 + 业务库端到端 HTTP 检查 |
| 前端生产构建 `npm run build` | **成功** | Vite 5.4.21，页面按路由懒加载拆分 |
| 浏览器系统功能测试 | **16 / 16 场景通过** | 用户购票-支付-退票闭环、管理端主要操作，无控制台错误 |

**并发一致性专项**（真实 MySQL 事务与行锁）：20 个线程抢 5 张票，仅 5 单成功、15 单返回 409，余票为 0；同一已支付订单 10 个并发退票请求仅 1 次成功，退票记录仅 1 条，库存只恢复一次；同一订单支付与取消并发竞争恰好一个成功；最终“有效订单占用 + 可用库存 = 定员”恒等式成立。

### 重新运行测试

```powershell
# 1) 重置测试库（脚本会自动替换数据库名为 se_train_ticket_test）
powershell -ExecutionPolicy Bypass -File scripts/init-test-db.ps1

# 2) 设置 ticket_app 的测试库密码并运行 JUnit 测试
$env:TEST_DB_PASSWORD = '你的ticket_app密码'
cd backend
$env:JAVA_HOME = 'C:\Java\jdk-17'
mvn test
# 预期：Tests run: 38, Failures: 0, Errors: 0, Skipped: 0

# 3) 后端启动后运行接口冒烟测试（会创建临时数据；完成后可重置业务库）
cd ..
powershell -ExecutionPolicy Bypass -File scripts/smoke-test.ps1
# 预期末行：Smoke test summary: 45 passed, 0 failed
```

完整的测试环境、用例说明、实际结果、缺陷修复与已知限制见 [`docs/06-测试报告.md`](docs/06-测试报告.md)。

## 9. 界面预览

| 用户端首页 | 车票综合查询 |
| --- | --- |
| ![首页](docs/screenshots/home.jpg) | ![查询](docs/screenshots/search.jpg) |
| **填写订单** | **模拟收银台** |
| ![填写订单](docs/screenshots/booking.jpg) | ![收银台](docs/screenshots/payment.jpg) |
| **订单详情（支付成功）** | **退票预览与手续费** |
| ![订单详情](docs/screenshots/order-detail-paid.jpg) | ![退票预览](docs/screenshots/refund-dialog.jpg) |
| **个人中心** | **管理端数据看板** |
| ![个人中心](docs/screenshots/profile.jpg) | ![数据看板](docs/screenshots/admin-dashboard.jpg) |

## 10. 软件工程文档

所有文档位于 `docs/`，内容与实际实现保持一致；图表使用 Mermaid 编写，可在 GitHub、VS Code、Typora 等工具中渲染。

| 文档 | 内容 |
| --- | --- |
| [`docs/01-需求规格说明书.md`](docs/01-需求规格说明书.md) | 可行性、角色、用例图、功能需求、业务规则、DFD 0/1 层数据流图、非功能需求、验收标准 |
| [`docs/02-系统设计说明书.md`](docs/02-系统设计说明书.md) | 技术选型、总体架构图、功能结构图、前后端模块、安全设计、关键设计决策、部署架构 |
| [`docs/03-详细设计说明书.md`](docs/03-详细设计说明书.md) | 核心类图、订单状态图、核心业务流程图、顺序图、库存/退款/并发算法、前端详细设计、异常处理 |
| [`docs/04-数据库设计说明书.md`](docs/04-数据库设计说明书.md) | E-R 图、关系模式、9 张表完整数据字典、约束与索引、一致性验证 SQL、模拟数据说明 |
| [`docs/05-接口设计文档.md`](docs/05-接口设计文档.md) | 统一约定、枚举、41 个接口总览、请求/响应示例、错误码、调用示例 |
| [`docs/06-测试报告.md`](docs/06-测试报告.md) | 测试环境、38 项自动化测试结果、并发专项、45 项冒烟结果、16 组浏览器系统测试、缺陷记录与限制 |
| [`docs/07-部署与运行指南.md`](docs/07-部署与运行指南.md) | 数据库初始化、配置、后端/前端启动与构建、Nginx 示例、测试命令、常见问题排查 |
| [`docs/08-课程设计报告.md`](docs/08-课程设计报告.md) | 课程设计报告正文（摘要、需求、设计、实现、测试、总结与展望） |
| [`environment.txt`](environment.txt) | 本机实际验证环境、项目专用 MySQL 初始化/启停、配置与常用验证命令 |
| [`Updatelog.md`](Updatelog.md) | 按阶段记录实际开发过程、决策、验证结果与问题修复 |
| [`docs/screenshots/`](docs/screenshots/) | 实际运行系统浏览器联调截图 |

## 11. 开发过程与版本控制

- 采用 Git 进行版本控制，主分支 `main` 保存稳定版本；每个主要阶段完成后使用中文简要说明提交并推送到远程仓库；
- 提交类型遵循 Conventional Commits：`chore`、`feat`、`test`、`docs`、`fix`、`style` 等；
- 开发过程记录见 [`Updatelog.md`](Updatelog.md)。主要提交阶段：
  1. `chore: 初始化数据库脚本与后端基础框架`
  2. `feat: 完成前后端核心业务与全部页面`
  3. 测试、文档与收尾提交（详见 `git log` 与 `Updatelog.md`）
- **敏感信息管理**：数据库密码与 JWT 密钥只存在于未提交的本地配置或环境变量中；仓库仅提供占位模板。`.gitignore` 忽略 `.local/`、`application-local.yml`、`node_modules/`、`dist/`、`target/` 等。

## 12. 项目范围说明

- 本项目为软件工程课程设计项目，仅用于教学实践及软件工程开发流程验证；
- 使用本地模拟列车、车票、票价与支付数据，不接入中国铁路 12306 或真实支付平台；
- 支付与退款均为模拟操作，不产生真实资金流转，也不会发送真实短信/邮件；
- 按列车席别管理库存，暂不实现复杂座位分配、候补购票、改签、中途站区间售票；
- 不引入微服务、消息队列、分布式事务等超出课程设计规模的技术；
- 自动化测试需要可访问的 MySQL 测试库（脚本已提供）；前端 E2E 自动化未纳入仓库，浏览器联调结果记录在测试报告中。

## 13. 项目信息

| 项目 | 内容 |
| --- | --- |
| 学校 | 中国计量大学 |
| 学院 | 信息工程学院 |
| 课程 | 软件工程课程设计 |
| 学年 | 2026—2027 学年第 1 学期 |
| 项目名称 | 车票预订系统（轨行票务 RailGo） |
| 指导教师 | 张兆娟 |
| 课程设计时间 | 2026 年 12 月 21 日—12 月 24 日（开发与验证于 2026 年 12 月 15 日完成） |
| 项目仓库 | [se-train-ticket](https://github.com/MengXJ0410/se-train-ticket) |

## 14. 参考资料

- [Spring Boot 官方文档](https://docs.spring.io/spring-boot/)
- [Spring Security 官方文档](https://docs.spring.io/spring-security/reference/)
- [MyBatis 官方中文文档](https://mybatis.org/mybatis-3/zh_CN/index.html)
- [Vue 官方中文文档](https://cn.vuejs.org/)
- [Element Plus 官方文档](https://element-plus.org/zh-CN/)
- [Vite 官方中文文档](https://cn.vitejs.dev/)
- [MySQL 官方文档](https://dev.mysql.com/doc/)
- [中国铁路 12306](https://www.12306.cn/)（仅业务参考）
- [Conventional Commits](https://www.conventionalcommits.org/zh-hans/v1.0.0/)

---

本项目仅用于软件工程课程设计、学习交流及教学实践，与中国铁路 12306 官方系统无关。
