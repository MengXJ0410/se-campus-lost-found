# 开发日志（Updatelog）

> 本文件按时间顺序记录车票预订系统的实际开发过程、关键决策、验证结果与问题修复，内容与仓库代码保持一致。

## 2026-12-15

### 1. 工程检查与环境搭建
- 检查仓库：初始仅包含 `README.md`，分支 `main`，远程仓库 `origin` 已配置。
- 检查本机环境：Windows 11、JDK 17（`C:\Java\jdk-17`，17.0.14）、Maven 4.0.0-rc-5、Node.js v24.11.0、npm 11.6.1、MySQL 8.0.43。
- 系统 MySQL80 服务已占用 3306 端口且无法用已知口令连接，为避免影响已有服务，在项目内新建独立 MySQL 实例：
  - 数据目录 `.local/mysql-data`（已忽略提交）
  - 配置文件 `.local/my-local.cnf`
  - 端口 `3307`，仅监听 `127.0.0.1`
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
