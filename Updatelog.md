# 开发日志（Updatelog）

> 本文件按时间顺序记录项目的实际开发过程、关键决策、验证结果与问题修复。项目最初为“车票预订系统”，2026-12-21 起按课程要求调整为“校园失物招领系统（量寻失物招领）”，下文保留车票系统阶段的历史记录，并完整记录改造过程。

## 2026-12-15

### 1. 工程检查与环境搭建
- 检查仓库：初始仅包含 `README.md`，分支 `main`，远程仓库 `origin` 已配置。
- 检查本机环境：Windows 11、JDK 17（`C:\Java\jdk-17`，17.0.14）、Maven 4.0.0-rc-5、Node.js v24.11.0、npm 11.6.1、MySQL 8.0.43。
- 系统 MySQL80 服务已占用 3306 端口且无法用已知口令连接，为避免影响已有服务，在项目内新建独立 MySQL 实例：
  - 数据目录 `.local/mysql-data`（已忽略提交）
  - 配置文件 `.local/my-local.cnf`
  - 端口 `13307`，仅监听 `127.0.0.1`
  - 数据库 `se_train_ticket` 与自动化测试库 `se_train_ticket_test`
  - 应用账号 `ticket_app`（仅授予两个业务库权限），密码保存在未提交的本地配置中。
- 在根目录新增 `environment.txt`，记录已验证环境、项目专用 MySQL 初始化/启动/停止方式、前后端启动步骤、演示账号和注意事项；新增 `backend/src/main/resources/application-local.yml.example` 与 `database/create-app-user.sql.example`。

### 2. 数据库设计与初始化脚本
- 完成 `database/schema.sql`：包含 9 张表
  - `sys_user`、`station`、`train`、`train_seat`、`train_schedule`、`ticket_inventory`、`ticket_order`、`order_passenger`、`refund_record`
- 关键约束设计：
  - 用户/车站代码/车次/订单号/退票单号唯一约束；发车计划 `(train_id, depart_datetime)` 唯一。
  - 订单状态检查约束、票数 1-4、金额恒等式 `total_amount = unit_price * quantity`。
  - 库存检查约束 `0 <= available_stock <= total_stock`。
  - `refund_record.order_id` 唯一约束作为防止重复退票的数据库兜底。
  - 发车计划保存车次、类型、时刻快照，避免修改列车模板影响历史计划与订单显示。
- 完成 `database/seed.sql`：
  - 5 个用户（1 管理员 + 4 普通用户，BCrypt 密码哈希）。
  - 15 个车站、16 趟列车（G/D/C/Z/T/K 类型）、44 条席别模板。
  - 使用 MySQL 8 递归 CTE 生成从执行当天起 14 天共 224 条发车计划、602 条库存记录。
  - 12 笔示例订单，覆盖待支付、已支付、已取消、已退票四种状态及多乘车人场景，另有 3 条退票记录。
  - 末尾通过订单聚合自动校准可用库存。
- 实际执行 `schema.sql` 与 `seed.sql` 验证成功：
  - 用户 5、车站 15、列车 16、发车计划 224、库存 602、订单 12、退票记录 3。
  - 校验库存恒等式（可用库存 = 定员 - 待支付/已支付订单占用）违规记录数为 0。

### 3. 后端工程初始化
- 创建 Maven 工程 `backend/`：Spring Boot 3.3.4、Java 17、Spring MVC、Spring Security、MyBatis 3.0.3、MySQL Connector/J、JJWT 0.12.6、Springdoc OpenAPI、Lombok、JUnit 5。
- 配置 `application.yml`：统一响应、Jackson 时区、MyBatis 下划线映射与 XML 位置；敏感配置通过默认 `local` profile 从 `application-local.yml` 加载，该文件已加入 `.gitignore`。
- 已实现基础层：
  - 统一响应 `ApiResponse`、分页结果 `PageResult`、业务异常 `BusinessException`、全局异常处理。
  - 7 个业务枚举、9 个实体、全部请求/响应 DTO。
  - JWT 生成/校验、认证过滤器、401/403 JSON 处理器、Spring Security 无状态配置与 CORS、Swagger 配置。
  - 10 个 Mapper 接口及对应 XML，覆盖用户、车站、列车、席别模板、发车计划、库存、订单、乘车人、退票记录、统计查询。
  - 已实现认证、用户、车站服务；订单、发车计划、车票查询等服务及控制器正在继续开发。

### 4. 后端业务功能实现与启动验证
- 完成全部后端业务服务与控制器：
  - 认证与用户：注册（自动登录）、登录、个人信息查询/修改、修改密码；管理端用户查询、新增、编辑、启用/禁用、重置密码，包含“不能修改自己的角色/状态”“至少保留一名启用管理员”等保护规则。
  - 车站：公开启用列表、管理端分页查询与增删改，被列车或发车计划引用的车站禁止删除。
  - 列车：车次、区间、时刻、到达日偏移、席别模板（票价/默认库存）管理；保存时计算历时并校验席别不重复；已有发车计划的列车禁止删除。
  - 发车计划：新建时复制列车快照及席别库存；支持按车次/日期/状态查询、停售/恢复/停运/删除；停运前校验不存在待支付或已支付订单。
  - 车票库存：`PUT /api/admin/schedules/{scheduleId}/inventories/{inventoryId}` 仅调整票价与定员，在 `READ_COMMITTED` + 行锁下按“定员 − 有效订单占用”重算可用库存，防止与下单并发导致账实不符。
  - 车票查询：`GET /api/tickets/search` 支持出发站、到达站、日期、列车类型、价格区间、排序（出发时间/历时/价格）与分页；公开计划详情返回各席别余票与可预订标识。
  - 订单核心：下单（1-4 位乘车人，悲观锁读取库存行后条件扣减，事务内写订单/乘车人）、模拟支付（30 分钟时限）、用户/管理员取消待支付订单、定时任务扫描超时订单并独立事务取消释放库存、退票预览与退票（按距发车 48h/24h/2h 分档收取 5%/10%/20%，不足 2 小时或已发车不可退）。
  - 统计：管理端看板返回用户/车站/列车/计划/订单指标、营收与退款、近 7 天订单趋势、车型已售分布、热门线路 Top 5。
- 安全：JWT（HS256）过滤器每次请求从数据库校验用户启用状态；无状态 Security 配置；`/api/admin/**` 要求 ADMIN；统一 401/403 JSON；使用 `@AuthenticationPrincipal` 做订单归属校验（他人订单返回 404，避免泄露订单是否存在）。
- 问题修复：首次打包运行发现本地缓存的 `springdoc-openapi 2.8.14` 与 Spring Boot 3.3.4 不兼容（`LiteWebJarsResourceResolver` 类缺失导致启动失败），将版本调整为 `2.6.0` 后启动成功；后续排除 `UserDetailsServiceAutoConfiguration` 去掉无用的默认安全密码告警。
- 实际启动后端（Java 17，jar 运行）并完成首轮接口冒烟：
  - `/api/health` UP；启用车站 15 个。
  - 查询 2026-12-16 北京南→上海虹桥返回 2 趟（G101/G103），G101 最低可售票价 ¥553.00，3 个席别。
  - admin 登录成功；管理端看板、订单列表（含乘车人）正常；未携带令牌访问 `/api/admin/dashboard` 返回 HTTP 401。

### 5. 前端工程与页面实现
- 初始化 `frontend/`：Vue 3.5、Vue Router 4、Pinia 2、Element Plus 2.8、Axios 1.7、ECharts 5.5、Vite 5；配置 `/api` 代理到 8080。
- 建立自定义视觉体系（`src/styles/main.css`）：以深海军蓝 + 亮蓝 + 琥珀点缀为主色，统一圆角、阴影、状态徽标、按钮、表格、弹窗与响应式断点；不是 Element Plus 默认样式拼接。
- 实现公共能力：Axios 拦截器（注入 Bearer Token、统一错误提示、401 清理会话并跳转登录）、Pinia 认证状态、路由守卫（requiresAuth / requiresAdmin）、日期金额格式化工具、状态徽标、退票对话框、品牌 Logo、认证页壳组件。
- 用户端页面：
  - 首页：Hero 品牌区与车票视觉、综合查询面板（出发/到达站、交换、日期、车型、价格区间）、热门线路、购票流程、平台特性、完整页脚。
  - 查询结果页：紧凑搜索栏、查询摘要、排序（出发/历时/价格）、侧边筛选（车型、价格区间与快捷区间）、分页、席别余票与预订按钮、空状态与骨架屏。
  - 填写订单页：行程信息、动态乘车人（最多 4 人，表单校验与去重）、联系方式、席别切换（售罄席别禁用）、订单摘要；提交后跳转收银台。
  - 收银台：支付倒计时、三种模拟支付方式、订单信息与乘车人脱敏展示、取消订单；超时自动刷新为已取消；支付成功跳转详情并显示成功横幅。
  - 我的订单：状态标签、关键词搜索、订单卡片、去支付/取消/申请退票（弹窗预览手续费与退款金额）/查看详情、分页。
  - 订单详情：支付成功横幅、状态摘要、车票与乘车人、订单/支付/退票信息、费用明细、退票入口。
  - 个人中心：账户概览、基本信息修改、修改密码。
  - 登录/注册：分栏品牌视觉 + 表单校验 + 演示账号一键填充；注册后自动登录。
  - 404 页面。
- 管理端页面（经典后台布局）：
  - 数据看板：4 个指标卡、ECharts 近 7 天订单趋势（柱+折线双轴）、车型分布环图、热门线路 Top 5、快捷入口。
  - 用户管理、车站管理、列车管理（含动态席别模板编辑）、发车计划（新建、筛选、状态切换、票价库存抽屉与定员调整）、订单管理（筛选、详情抽屉、取消未支付订单）。
- 构建：`npm run build` 成功（Vite 5.4.21）。
- 浏览器实际联调（Chromium 1000×700 视口）：
  - 首页无控制台错误，加载 15 个车站与 6 条热门线路。
  - 使用演示用户 `demo` 登录后查询北京南→上海虹桥（2026-12-16）：2 条结果，预订 G101 二等座（¥553.00），填写乘车人并提交，进入收银台（倒计时 00:29:57），使用支付宝模拟支付成功，订单详情显示“支付成功，行程已确认”。
  - 申请退票：距发车约 10 小时，按 20% 计算手续费 ¥110.60，实际退款 ¥442.40；确认后退票完成，订单详情显示已退票、退款单号及退票原因。
  - 切换管理员 `admin` 登录：看板 4 个指标卡、2 个 ECharts 图表、5 条热门线路渲染成功；用户/车站/列车/发车计划/订单 5 个管理页均加载出数据且无控制台错误。
  - 通过界面新增车站“郑州东”（共 16 条）；新建重复发车计划时后端正确返回 409 冲突提示“该列车当日已存在发车计划，请勿重复创建”；发车计划票价库存抽屉展示定员、占用与可售余票。
- 联调中修复：
  - `AuthShell` 与 `ProfileView` 中 `> * { position: relative }` 误覆盖了绝对定位的装饰光晕，导致容器被撑高；改为 `> :not(装饰元素)` 后登录页高度恢复正常。
  - 订单详情在退票完成后清理 `?paid=1` 查询参数，避免成功横幅残留。

### 6. 自动化测试建设与执行
- 在 `backend/src/test/` 新增 8 个测试类，共 38 项 JUnit 5 测试：
  - 单元测试 18 项：
    - `JwtTokenProviderTest`（5）：令牌生成/校验/解析、篡改拒绝、异密钥拒绝、空/畸形令牌拒绝、短密钥启动失败。
    - `OrderRefundPolicyTest`（8）：Mockito 测试退票手续费 5%/10%/20% 三档、不足 2 小时与已发车不可退、已退票/待支付提示、他人订单返回 404。
    - `TicketQueryServiceTest`（5）：同站、过去日期、价格倒挂、非法排序校验及排序参数归一化。
  - 集成测试 20 项（`@SpringBootTest + MockMvc + @ActiveProfiles("test")`，连接真实 MySQL 测试库 `se_train_ticket_test`，`MockMvc` 走完整过滤链）：
    - `AuthSecurityIntegrationTest`（5）：注册登录、资料修改、改密、禁用用户与旧令牌失效、401/403 权限矩阵、管理端用户管理与自我保护。
    - `TicketQueryIntegrationTest`（5）：查询结果与席别、车型/价格筛选、价格/历时排序、分页、非法参数 400、公开详情 404、停售计划从用户查询消失与恢复。
    - `OrderLifecycleIntegrationTest`（5）：下单扣库存 → 支付 → 退票预览 → 退票 → 重复退票拒绝与库存恢复；用户/管理员取消；超时订单支付时自动取消并恢复库存；订单归属 404 与参数校验失败不扣库存；临近发车/已发车不可退与恢复时间后可退。
    - `AdminManagementIntegrationTest`（4）：车站 CRUD 与引用保护、列车/发车计划生命周期与校验、库存定员调整与防超售、数据看板统计。
    - `ConcurrencyIntegrationTest`（1）：20 线程抢 5 张票仅 5 单成功/15 单 409；同一已支付订单 10 线程并发退票仅 1 次成功、退票记录 1 条、库存只恢复一次；支付/取消并发竞争恰好一个成功；最终占用 + 可用 = 定员。
- 新增 `backend/src/test/resources/application-test.yml`（测试专用 JWT 密钥、关闭定时扫描、测试数据源通过 `TEST_DB_URL/TEST_DB_USERNAME/TEST_DB_PASSWORD` 配置）与 `scripts/init-test-db.ps1`（自动替换数据库名并重置测试库；脚本 ASCII-only 兼容 PowerShell 5.1）。
- 新增 `scripts/smoke-test.ps1`：对运行中后端与业务库执行 45 项端到端检查。
- 实际执行结果：
  - `scripts/init-test-db.ps1`：测试库初始化成功（users=5, schedules=224, orders=12）。
  - `mvn test`：**Tests run: 38, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**。
  - 重置业务库后启动最新 JAR，`scripts/smoke-test.ps1`：**45 passed, 0 failed**。
  - Swagger：`/v3/api-docs` 返回 200（32 个路径模板）；`/swagger-ui.html` 302 跳转 `/swagger-ui/index.html` 最终 200。
  - 前端再次 `npm run build` 成功（19.54s）。

### 7. 补充浏览器系统联调
- 在已有用户购票—支付—退票闭环基础上，继续实际验证管理端操作与用户端其他页面：
  - 普通用户 `demo` 的“我的订单”页显示 3 张种子订单卡片（2 已支付、1 已退票），5 个状态标签与分页正常；个人中心 CSS 修复后账户卡高度与布局正常，页面截图保存。
  - 管理员用户管理界面：新增用户 `uiuser8362`（界面测试），搜索得到 1 条记录，编辑真实姓名为“界面测试已改”，均提示成功并刷新表格。
  - 管理员发车计划界面：新建对话框选择 G103 后实时预览三个席别模板；对已存在的次日 G103 提交得到 409 提示“该列车当日已存在发车计划，请勿重复创建”；选择 G101 并通过日期面板选择 2026-12-29（种子范围之外）成功创建计划，列表定位到该日期并显示三个席别库存 20/20、60/60、420/420。
  - 票价与库存抽屉：查看 K105 硬卧/硬座库存；通过界面将硬卧调整为 ¥245.00、定员 61，弹窗实时显示可用库存 61 张，保存成功后抽屉刷新为 ¥245.00、61/61。
  - 列车管理编辑对话框：G7011 车次、区间、时刻、历时“2时40分”与三个席别模板正确回填，保存后提示“列车信息已更新”，列表刷新。
- 联调结束后重新执行 `schema.sql` 与 `seed.sql`，业务库恢复为干净种子数据：用户 5、车站 15、列车 16、发车计划 224、库存 602、订单 12、退票记录 3；库存不变量违规 0。后端健康检查 UP，前端开发服务 200。

### 8. 文档整理与收尾
- 编写并校对 `docs/` 全部文档与 Mermaid 图表：
  - `01-需求规格说明书.md`：可行性、角色、用例图、用例说明、功能需求（FR-U/FR-A）、业务规则（BR）、DFD 0/1 层数据流图、非功能需求、验收标准。
  - `02-系统设计说明书.md`：技术选型、总体架构图、前后端结构、功能结构图、安全与统一响应设计、关键设计决策、视觉设计、部署架构。
  - `03-详细设计说明书.md`：核心类图、订单状态图、查询/预订/退票/超时取消流程图、下单支付/退票/库存调整/登录顺序图、关键算法、前端详细设计、异常处理。
  - `04-数据库设计说明书.md`：E-R 图、9 张表完整数据字典、约束/索引、快照设计、模拟数据说明、一致性验证 SQL。
  - `05-接口设计文档.md`：通用约定、枚举、全部接口总览、请求/响应示例与错误码、调用示例。
  - `06-测试报告.md`：实际测试环境、38 项自动化结果、并发专项、45 项冒烟、16 组浏览器系统测试、缺陷 D-01 至 D-06 及修复、已知限制。
  - `07-部署与运行指南.md`：数据库初始化、应用账号、本地配置、启动/构建、测试命令、Nginx 示例、常见问题排查。
  - `08-课程设计报告.md`：课程设计报告正文（摘要、需求、设计、实现、测试、总结、参考资料）。
  - `docs/screenshots/`：保存实际运行的 9 张界面截图（首页、登录、查询、订单填写、收银台、订单详情、退票弹窗、个人中心、管理端看板）。
- 更新根目录 `README.md`：功能概览、实际技术版本、架构图、数据库表、目录结构、快速开始（两种 MySQL 部署方式）、演示账号、测试结果与重跑命令、界面预览、文档索引、Git 规范、范围说明与项目信息。
- 更新 `environment.txt`：补充测试库初始化脚本、`TEST_DB_PASSWORD`、测试预期、Swagger 检查、文档索引、脚本 ASCII/springdoc 版本注意事项。
- 最终检查：`.gitignore` 忽略 `.local/`、`application-local.yml`、`.env`、`target/`、`node_modules/`、`dist/`；仓库中不包含真实数据库密码与 JWT 密钥；最新代码与文档提交并推送至远程 `main`。

## 2026-12-21

### 1. 选题调整与品牌确定
- 按课程要求将系统由“车票预订系统（RailGo）”调整为“校园失物招领系统”，品牌名确定为 **量寻失物招领（LIANGXUN LOST & FOUND）**。
- 选题理由：失物招领不涉及库存、支付、退款、超时取消等复杂交易逻辑，改造范围可控；业务闭环清晰（发布 → 审核公示 → 查询匹配 → 认领申请 → 审核 → 线下交接 → 确认归还），更贴合校园公益场景。
- 技术架构保持不变：Spring Boot 3.3.4 + MyBatis + Spring Security/JWT + MySQL 8 + Vue 3 + Element Plus + Vite，继续采用单体分层架构，不引入微服务或消息队列。
- 远程仓库地址调整为 `https://github.com/MengXJ0410/se-campus-lost-found.git`；包名统一为 `com.campuslostfound`，Maven 产物为 `campus-lost-found-backend-1.0.0.jar`，数据库为 `campus_lost_found` / `campus_lost_found_test`，应用账号为 `lostfound_app`。
- 全站品牌文本由“青禾失物招领 / QINGHE”替换为“量寻失物招领 / LIANGXUN”，包括前端页面、Logo、路由标题、`index.html`、后端服务名、数据库脚本与种子数据；后续联调中发现 `frontend/index.html` 仍残留“青禾”标题，已一并修复。

### 2. 数据库重构（7 张表）
- 重写 `database/schema.sql`：移除车站、列车、席别、发车计划、库存、订单、乘车人、退票等 9 张车票表，新建 7 张表：
  - `sys_user`、`category`、`campus_location`、`item_post`、`item_image`、`claim_application`、`notification`。
- 关键约束：
  - 用户名、分类名、地点名、认领编号唯一；外键关联分类/地点/发布者/信息/申请人；`claim_application` 增加 `claimant_id <> publisher_id` 检查约束防止自认领；各状态/类型字段均有 CHECK 约束与索引。
  - 信息状态机：`PENDING_REVIEW → PUBLISHED → RESERVED → COMPLETED`，另有 `REJECTED`、`OFF_SHELF`；认领状态机：`PENDING → APPROVED → COMPLETED`，另有 `REJECTED`、`CANCELLED`。
- 初版重写 `database/seed.sql`：5 用户、7 分类、10 地点、16 条信息（10 公示中 / 1 交接中 / 2 已完成 / 1 待审核 / 1 驳回 / 1 下架）、7 条认领、8 条通知；时间基于 `DATE_SUB(NOW(), INTERVAL ...)` 生成，保证看板近 7 天趋势有数据。（后续按用户提供的两张实拍图追加 2 个地点与 2 条带图信息，最终基线见第 9 节：12 地点、18 信息、2 张实拍图。）

### 3. 示例账号与用户资料字段调整
- 按用户要求将示例账号改为：姓名 **孟鑫杰**，男，大三，计算机科学与技术4班，学号 **2400303409**，账号 **1145141919810**，密码 **123456**（种子写入其 BCrypt 哈希；注册/改密策略仍为 6–32 位且同时包含字母和数字）。
- `sys_user`、`User`、`UserProfileResponse`、`UpdateProfileRequest`、`RegisterRequest`、`AdminUserCreateRequest`、`AdminUserUpdateRequest`、`UserMapper`/`UserMapper.xml`、`AuthService`、`UserService` 增加 `gender/grade/major/className/studentNo` 字段的读写与校验；前端个人中心、注册页、管理员用户管理页同步支持展示与编辑。
- 按用户要求**删除电子邮箱字段**：移除 `sys_user.email` 列、所有后端 DTO/实体/Service/Mapper 中的 email、前端注册/个人中心/用户管理中的邮箱输入与展示、页脚联系邮箱等，并全局清理残留的 `qinghe/QINGHE/青禾/张小明` 等旧文案。

### 4. 后端失物招领业务实现
- 重写后端包结构与业务：`com.campuslostfound` 下包含 common、config、controller（17 个）、dto、entity（7 个）、enums（PostType/PostStatus/ClaimStatus/UserRole）、mapper（7 个接口 + XML）、security、service（Auth/User/Category/Location/Post/Claim/Notification/FileStorage/Dashboard）。
- 用户端接口：注册/登录、个人资料、修改密码；公开分类/地点/高发地点；信息综合查询/详情/发布；我的发布列表/详情/编辑/下架/重新公示/删除；认领提交/列表/详情/审核通过/驳回/撤销/确认归还；站内通知列表/未读数/已读/全部已读；图片上传。
- 管理端接口：数据看板、用户管理（新增/编辑/禁用/重置密码/自我保护）、分类管理、地点管理、信息管理（审核/违规下架/删除）、认领记录只读查询。
- 业务规则落地：
  - 发布后进入待审核，管理员审核通过后公示；驳回必须填写备注。
  - 分类、地点由管理员维护，被引用的不可删除只能停用，停用后不可用于发布。
  - 认领不能针对自己的信息，同一用户同一信息不能重复提交待处理申请；通过一条申请时其余待审核申请自动驳回并通知；发布者确认归还后信息与认领同时变为已完成。
  - 发布者下架公示中信息时自动关闭待审核认领并通知申请人；管理员违规下架 RESERVED 信息时同步取消已通过认领并通知双方。
  - 已有认领记录的信息不可删除（发布者与管理员均受限）。
  - 通知全部为站内通知；图片上传按文件魔数识别 JPG/PNG/GIF/WEBP，单张 ≤ 5MB、最多 5 张。
- 并发一致性：认领的通过/驳回/撤销/确认归还统一采用“先锁 `item_post` 行、再锁 `claim_application` 行”的加锁顺序，配合条件状态更新，避免并发审核两条申请或与管理员下架并发时出现死锁/脏状态；`ClaimService` 相应重构后同步更新了单元测试 Mock。

### 5. 按用户反馈调整：图片与公示中编辑
- 用户指出展示物品不应使用生成的示例图：删除 `frontend/public/seed/` 下全部 15 张预置 SVG 及 `scripts/generate-seed-images.mjs`，`database/seed.sql` 中所有封面与图片改为 `NULL` 且不再插入 `item_image` 记录；删除前端 `DEFAULT_POST_IMAGE` 常量，卡片、详情画廊、认领卡片、管理端信息列表/详情/认领抽屉在无图或加载失败时统一显示渐变色占位区域“发布者暂未上传图片”。
- 用户要求“失物招领”支持发布者修改信息以便后续替换真实图片：调整 `PostService.update` 允许 `PUBLISHED` 状态直接编辑并立即生效（状态保持 `PUBLISHED`、无需重新审核），`RESERVED/COMPLETED` 仍不可编辑；待审核/驳回/下架状态编辑后仍重新进入 `PENDING_REVIEW` 并清空审核备注。`PostRequest` 图片 URL 校验仅允许 `/uploads/images/**` 或 `http(s)://`，拒绝旧 `/seed/*` 地址。
- 前端 `PublishView.vue` 对公示中信息显示“保存修改（立即生效）”与相应提示；`MyPostsView.vue` 对公示中信息显示“编辑 / 换图”按钮。

### 6. 前端页面与最终界面
- 前端全部重写为失物招领页面：用户端首页、信息大厅、信息详情、发布/编辑信息（图片上传最多 5 张）、我的发布、认领中心（我发起的/我收到的、审核/撤销/确认归还）、消息通知、个人中心（含学籍信息、无邮箱）、登录、注册、404；管理端数据看板（ECharts 趋势/分类分布/高发地点）、用户管理、分类管理、地点管理、信息管理、认领记录。
- 示例登录页“示例账号 · 孟鑫杰”一键填充 `1145141919810 / 123456`；品牌 Logo、认证页壳组件、公共卡片/状态徽标全部改为量寻品牌视觉。
- `npm run build` 成功；修复了 `frontend/index.html` 旧标题与 Vite 开发服务旧模块缓存导致管理端信息页白屏的问题（重启 Vite 后恢复，管理端全部页面无控制台错误）。

### 7. 自动化测试与冒烟
- 重写 `scripts/init-test-db.ps1`：数据库名替换为 `campus_lost_found` → `campus_lost_found_test`，校验 5 张核心表计数，保持 ASCII-only。
- 重写 `scripts/smoke-test.ps1` 为失物招领端到端检查，共 **124 项**：覆盖健康检查、公开查询/筛选/排序/分页/非法参数、认证与权限、注册/资料/改密、发布→审核→驳回→编辑→公示中直接编辑并上传真实图片→下架/重新公示/管理员下架、认领全闭环与驳回/撤销、通知已读/全部已读、管理端看板及用户/分类/地点/信息/认领管理与权限隔离。
- 新增/完善后端 JUnit 5 测试共 **10 个测试类、50 项**：
  - 单元测试 24 项：`JwtTokenProviderTest`(5)、`PostServiceTest`(7)、`ClaimServiceTest`(7)、`FileStorageServiceTest`(5)。
  - 集成测试 26 项（`@SpringBootTest + MockMvc + @ActiveProfiles("test")` 连接真实 MySQL 测试库）：`AuthSecurityIntegrationTest`(5)、`PostQueryIntegrationTest`(4)、`PostLifecycleIntegrationTest`(5)、`ClaimLifecycleIntegrationTest`(4)、`AdminManagementIntegrationTest`(4)、`ConcurrencyIntegrationTest`(4，覆盖并发重复认领、并发审核仅一条通过、完成 vs 撤销竞态、管理员下架 vs 通过竞态)。
- 实际执行结果：
  - `scripts/init-test-db.ps1`：users=5, categories=7, locations=10, posts=16, claims=7。
  - `mvn -B test`：**Tests run: 50, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**。
  - `scripts/smoke-test.ps1`（干净种子业务库 + 最新后端）：**Passed: 124, Failed: 0**。
  - 冒烟后重新执行 `schema.sql` + `seed.sql` 并重启后端，业务库恢复干净演示数据。

### 8. 浏览器联调、截图与文档
- 使用 Chromium 实际浏览器逐页验证最终版本：用户端首页、信息大厅、信息详情（无图占位）、发布信息、我的发布（公示中显示“编辑 / 换图”）、认领中心、消息通知、个人中心（孟鑫杰 / 男 / 大三 / 计算机科学与技术4班 / 2400303409，无邮箱）、登录（示例账号填充）、注册；管理端数据看板、用户管理（姓名/学籍信息列）、信息管理、认领记录、分类管理、地点管理。全部页面加载正常、无控制台错误。
- 重新拍摄并替换 `docs/screenshots/` 下全部 16 张最终界面截图：`home.jpg`、`posts.jpg`、`post-detail.jpg`、`publish.jpg`、`my-posts.jpg`、`claims.jpg`、`notifications.jpg`、`profile.jpg`、`login.jpg`、`register.jpg`、`admin-dashboard.jpg`、`admin-users.jpg`、`admin-posts.jpg`、`admin-claims.jpg`、`admin-categories.jpg`、`admin-locations.jpg`。
- 按“量寻失物招领”重写根目录 `README.md`、`environment.txt`、`docs/01-需求规格说明书.md` 至 `docs/08-课程设计报告.md`，内容与实际代码、7 张表、状态机、并发设计、50 项自动化测试与 124 项冒烟结果保持一致；`Updatelog.md` 保留车票系统历史并追加本次改造记录。
- 最终收尾：重新构建前端 `npm run build`、重新打包后端并重启验证 8080/5173/13307 服务正常；提交前检查 `.gitignore` 与仓库内容，确认不包含真实数据库密码、JWT 密钥或本地配置。

### 9. 追加用户提供的两张真实实拍图（最终基线）
- 用户提供两张实拍图及对应描述：“实验室619倒数第三排的小米充电宝”“教室621窗台上的 OPPO 蓝牙耳机”，要求直接加入系统展示。此前“种子数据不预置图片”的临时方案由本次实拍图接入替代（不再使用任何生成的示例图）。
- 从对话附件中提取原图并保存到 `backend/src/main/resources/static/uploads/images/`：
  - `seed-xiaomi-powerbank-619.jpg`（小米充电宝实拍图，235,655 字节）
  - `seed-oppo-earbuds-621.jpg`（OPPO 蓝牙耳机实拍图，477,095 字节）
- 修改 `WebConfig.addResourceHandlers`：`/uploads/**` 同时映射运行时上传目录与 `classpath:/static/uploads/`，优先读取运行时上传文件，找不到时回退到 jar 内置种子实拍图。
- 更新 `database/seed.sql`：
  - 新增地点 `实验室619`、`教室621`（教学区），校园地点由 10 个增至 12 个。
  - 新增两条 `PUBLISHED` 失物招领信息（post 17、18），发布者为孟鑫杰，分类为电子产品，封面分别指向上述两张实拍图，`place_detail` 分别为“实验室619倒数第三排”“教室621窗台”。
  - `item_image` 新增 2 条记录对应两张实拍图；其余信息仍保持无图，由发布者自行上传。
- 更新测试与脚本：
  - `PostQueryIntegrationTest` 新增断言：公开列表包含小米充电宝与 OPPO 蓝牙耳机信息，地点分别为实验室619/教室621，封面与 `images` 为对应实拍图地址，其余种子信息仍无图。
  - `scripts/smoke-test.ps1` 增加 6 项检查（两张种子信息封面展示、详情各返回 1 张图、两个图片 URL 均返回 200 且 `image/jpeg`），冒烟总数由 124 项增至 **130 项**。
- 实际验证结果（最终基线）：
  - `scripts/init-test-db.ps1`：users=5, categories=7, locations=12, posts=18, claims=7；`item_image`=2。
  - `mvn -B test`：**Tests run: 50, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**。
  - 重置业务库并重启最新 jar 后运行 `scripts/smoke-test.ps1`：**Passed: 130, Failed: 0**。
  - 直接访问 `http://127.0.0.1:8080/uploads/images/seed-xiaomi-powerbank-619.jpg` 与 `seed-oppo-earbuds-621.jpg` 均返回 200 `image/jpeg`；通过 Vite `/uploads` 代理同样返回 200。
- 浏览器重新联调并重拍全部 16 张截图（桌面视口）：首页 Hero 动态显示 12 条公示信息/7 分类/12 地点；信息大厅前两张卡片展示 OPPO 蓝牙耳机与小米充电宝实拍图，其余无图卡片显示占位；信息详情截图改用 post 17（小米充电宝实拍图）；我的发布展示演示账号名下两张带图信息与“编辑 / 换图”；管理端信息管理展示实拍图缩略图；数据看板更新为招领成功率 13.33%、信息 18（公示中 12 / 寻物 6 / 招领 9）、认领 7、注册用户 4、校园地点 12。全部页面无控制台错误。
- 同步更新 `README.md`、`environment.txt`、`docs/01`–`docs/08` 中的种子数据规模（12 地点、18 信息、2 张实拍图）、冒烟项数（130 项）、看板示例数值与浏览器联调记录。
- 最终业务库已重新执行 `schema.sql` + `seed.sql` 并重启后端，恢复为干净种子基线（5 用户、7 分类、12 地点、18 信息、2 张实拍图、7 认领、8 通知）。

### 10. 课程设计文档模板同步与交付文档更新
- 按学校提供的模板文件更新 `D:\se-kcsj\Docs\02课程设计任务书.docx` 与 `D:\se-kcsj\Docs\03课程设计方案.docx`，保留原有页眉、页脚、字体、段落与表格样式，原模板备份在 `.local/word-backup/`（不提交）：
  - 任务书：题目改为“量寻失物招领（校园失物招领系统）”，填写组长孟鑫杰与组员塔力哈尔、潘家毅、王严磊；内容要求改为失物招领信息发布/检索、用户注册登录与个人中心、认领申请/审核/交接/撤销、管理员与数据看板、需求分析与测试报告；实现技术改为 Java 17、Spring Boot 3.3.4、Spring MVC、Spring Security + JWT、MyBatis、MySQL 8.0、Vue 3、Element Plus、Vue Router、Pinia、Axios、ECharts、Vite，并说明使用事务与行锁保证一致性。
  - 课程设计方案：更新实现环境版本（Windows 11、JDK 17.0.14、Node.js 24.11.0、Maven 4.0.0-rc-5、MySQL 8.0.43）；需求分析改为游客/普通用户/管理员三角色与完整认领闭环；总体设计更新前后端分层、`/uploads/**` 映射与 classpath 种子图回退；数据库设计改为 7 张表（`sys_user`、`category`、`campus_location`、`item_post`、`item_image`、`claim_application`、`notification`）及约束/索引/状态机；核心业务 7 点改为环境搭建、注册登录与资料、信息发布与审核、综合查询、认领与交接并发控制、后台管理与看板、接口联调；测试验收写入实际结果（50 项自动化测试通过、130 项冒烟通过、前端构建成功、16 张截图）；进度安排与成果提交按 12 月 21~24 日更新；组员分工采用抽象表述：孟鑫杰作为组长负责总体设计、数据库、后端信息/认领/并发核心、管理端看板与联调、文档整合与答辩汇报等主要工作；其余成员分别协助数据库/测试、用户端联调、管理端与文档测试。
- 将更新后的两份 Word 文档复制到仓库 `docs/course-design/`，并新增 `docs/course-design/README.md`（课程设计基本信息、Word/Markdown 文档对应关系、打印与电子文档交付清单、答辩记录与小结待填项）。
- 更新根目录 `README.md`：新增“课程设计信息”表、`docs/course-design/` 目录结构与文档索引、仓库信息中的 Word 文档路径。
- 更新 `docs/07-部署与运行指南.md`：新增“8. 课程设计文档与交付清单”，列出基本信息、全部文档路径、打印书面文档与电子文档提交要求、演示前复核步骤。
- 更新 `docs/08-课程设计报告.md`：文首补充课程设计基本信息表与配套文档说明；更新 `environment.txt` 文档清单。
- 验证：两份 Word 文档正文与表格已全文检查，旧“车票/车站/列车/订单/退票/ticket/train”等关键词均无残留；仓库文档与代码中的最终基线（12 地点、18 信息、2 张实拍图、50 项自动化测试、130 项冒烟、16 张截图）保持一致。

### 11. 新增课程设计小结与课程设计报告填写，整理任务书分页
- 用户在 `D:\se-kcsj\Docs\` 中更新了任务书、设计方案并新增 `07课程设计小结.doc`、`08课程设计报告.doc` 模板；保留用户修改（如设计方案页眉“第_11_组”、潘家毅/王严磊学号等），并同步到仓库 `docs/course-design/`。
- **任务书版式整理**：按用户要求，“正式一页”只包含题目、内容要求、实现技术三部分；移除原模板中用于撑页的 18 个空白段落，改为在“打印书面文档：”前设置明确的分页符（`page_break_before`）。Word 导出 PDF 验证共 2 页：第 1 页为题目—内容要求—实现技术，第 2 页为打印书面文档/提交电子文档/验收答辩/其它要求，版式与用户要求一致。
- **07课程设计小结填写**：
  - 封面填写“题目：量寻失物招领（校园失物招领系统）”“第 11 组”；删除 5 人组模板多余的“5成员”列并按 4 人组重新分配列宽；填写学号/姓名/班级（塔力哈尔学号保持空白待补）、实际承担工作、承担技术点、工作难点、工作量占比（按用户要求采用“主要承担/协助参与”抽象表述，不写百分比数字）、个人工作经验总结；答辩表现与教师评分栏保持空白。
  - 正文填写“二、已实现功能、内容”（5 段：系统定位与闭环、用户端功能、发布与我的发布、认领与通知、管理端与种子数据）、“三、实现技术及步骤”（9 段：开发环境与架构、数据库设计、认证权限、发布审核与图片、综合查询、认领并发一致性、通知与看板、前端实现、开发联调步骤）、“四、其他补充”（7 段：测试验证、并发专项、缺陷迭代、文档交付、不足与改进、团队协作（抽象分工）、总结）。
  - 保存为更新后的 `D:\se-kcsj\Docs\07课程设计小结.doc`，导出 PDF 验证共 5 页，表头/表行/教师评语区排版正常。
- **08课程设计报告填写**：
  - 填写封面课程设计名称、学院、专业、组长、组员、指导老师、实验地点、完成起止时间。
  - 按模板全部标题填写正文：1 引言（背景与意义、目的、路线）；2 可行性研究（技术/经济/操作）；3 需求分析（功能识别与描述、0/1 层数据流图文字描述、数据字典、简要算法）；4 总体设计（模块结构、数据结构）；5 详细设计（输入设计、输出设计、数据库设计、模块设计、界面设计）；6 系统开发测试（功能模块与界面呈现、单元测试、10 组测试用例）；7 总结。
  - 在 6.1 插入 5 张最终界面截图（首页、信息大厅、信息详情、认领中心、管理端数据看板）并配图题；正文使用模板 Normal/Heading 样式、小四宋体/Times New Roman、首行缩进 2 字符、1.5 倍行距。
  - 保存为更新后的 `D:\se-kcsj\Docs\08课程设计报告.doc`，通过 Word 更新域与目录并导出 PDF 验证共 17 页（封面 1 + 目录 1 + 正文 15），目录页码已刷新，截图与正文排版正常。
- 仓库 `docs/course-design/` 同步更新任务书、设计方案（用户修改版）以及小结/报告的 `.doc` 原件与 `.docx` 副本；重写 `docs/course-design/README.md` 补充 07/08 说明与交付清单；更新 `README.md`、`docs/07-部署与运行指南.md`、`docs/08-课程设计报告.md`、`environment.txt` 的文档索引与交付要求。

### 12. 一键启动器迭代（中文编码、端口切换、数字菜单与后端数据流监控）
- 新增 `start-demo.bat` 与辅助脚本 `scripts/launcher.ps1`：启动时清理本项目遗留的 MySQL/后端 Java/前端 Vite/监控进程；若默认端口被其他程序占用则自动换端口（MySQL 13307-13350、后端 8080-8099、前端 5173-5199）；缺失后端 jar 或前端依赖时自动构建/安装；通过环境变量向 Spring Boot 注入实际数据库端口、向 Vite 注入实际后端代理地址与前端端口；退出/重启时清理全部服务并释放端口。
- 排查本机启动问题：Windows 重启后 3307 落入系统保留端口排除段（3307-3406），导致 MySQL 绑定失败；将项目 MySQL 端口统一调整为 13307，并同步配置模板、测试配置、初始化脚本与文档。
- 修复交互与编码：最初 `start-demo.bat` 使用 UTF-8 + LF 在 `cmd.exe` 下解析乱码，改为 **GBK（CP936）编码 + CRLF 换行 + `chcp 936`**；排查“按任意键无反应”定位到 Vite/后台子进程与控制台共享 stdin 抢占按键，改为 `start-demo.bat` 仅作为中文入口调用 `scripts/demo-ui.ps1`（UTF-8 BOM + CRLF），所有后台服务采用 `Start-Process` 独立启动且 stdin 指向空文件，不再抢占控制台输入。
- `scripts/demo-ui.ps1` 提供精简中文数字菜单（`Read-Host` 输入数字并回车）：`[1]` 退出系统、`[2]` 重启系统、`[3]` 重置演示数据、`[4]` 打开日志；前端/后端/MySQL 的运行状态直接显示在菜单顶部“量寻失物招领 运行中”区域；退出、重启均自动停服、清理旧进程并释放端口。另启动隐藏 `watchdog` 监控主窗口进程，关闭主窗口后也会自动清理全部服务与端口。
- 新增 `backend/.../config/RequestFlowLogFilter.java`：记录每个 `/api/**` 请求的进入、方法/路径、响应状态、耗时与当前登录用户；启动器通过 `LOGGING_LEVEL_COM_CAMPUSLOSTFOUND_MAPPER=DEBUG` 输出 MyBatis SQL/参数日志。
- 新增 `scripts/monitor.ps1`（UTF-8 BOM + CRLF）：启动器在后端就绪后新开独立终端窗口“后端数据流监控”，实时滚动显示后端 API 请求/响应与 SQL 执行日志；重启或退出时监控窗口随项目进程一并清理。
- 同步更新 `frontend/vite.config.js` 支持 `VITE_API_TARGET` / `VITE_PORT` 动态注入，更新 `README.md`、`environment.txt` 启动说明与端口说明，提交并推送相关代码；已自动化验证菜单流程 `5（状态）→ 2（重启）→ 1（退出）` 正常，退出后 13307/8080/5173 均释放。

