# 软件工程课程设计——车票预订系统
### 车票预订系统（Train Ticket Reservation System）

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-6DB33F)
![Vue](https://img.shields.io/badge/Vue-3.x-42B883)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1)
![Status](https://img.shields.io/badge/Status-Under%20Development-blue)

## 1. 项目简介

本项目为中国计量大学信息工程学院 2026—2027 学年第 1 学期《软件工程》课程设计项目。

项目旨在设计并实现一个基于 Web 的车票预订系统，参考铁路车票预订的基本业务流程，为用户提供车票综合查询、用户注册与登录、在线购票、退票及订单管理等功能，同时为系统管理员提供基础数据维护和业务管理功能。

系统采用 B/S 架构及前后端分离的开发模式，基于 Spring Boot、Vue 和 MySQL 实现，遵循经典的软件工程开发流程，完成需求分析、系统设计、编码实现、软件测试及相关文档编写。

## 2. 项目目标

- 实现按列车类型、票价、乘车日期、出发站及到达站等条件进行车票综合查询。
- 实现用户注册、登录及身份认证功能。
- 实现车票购买、退票及订单管理功能。
- 实现列车、车站、发车计划及车票库存的后台管理功能。
- 保证购票与退票过程中订单状态和库存数据的一致性。
- 完成规范的软件工程设计文档、测试报告及课程设计报告。

## 3. 技术栈

### 3.1 后端

| 技术 | 版本 | 用途 |
| --- | --- | --- |
| Java | JDK 17 | 后端开发语言 |
| Spring Boot | 3.x | 后端应用框架 |
| Spring MVC | 6.x | Web 请求处理 |
| MyBatis | 3.x | 数据持久化及 SQL 映射 |
| Spring Security | 6.x | 身份认证与权限控制 |
| JWT | - | 用户身份令牌 |
| Maven | 3.x | 项目构建及依赖管理 |
| Springdoc OpenAPI | 2.x | API 接口文档 |
| JUnit | 5.x | 单元测试及集成测试 |

### 3.2 前端

| 技术 | 版本 | 用途 |
| --- | --- | --- |
| Vue | 3.x | 前端开发框架 |
| JavaScript | ES6+ | 前端开发语言 |
| Element Plus | 2.x | UI 组件库 |
| Vue Router | 4.x | 页面路由管理 |
| Pinia | - | 全局状态管理 |
| Axios | 1.x | HTTP 网络请求 |
| Vite | - | 前端构建工具 |

### 3.3 数据库

| 技术 | 版本 | 用途 |
| --- | --- | --- |
| MySQL | 8.0 | 关系型数据库 |
| InnoDB | - | 数据存储及事务管理 |

### 3.4 开发工具

- IntelliJ IDEA
- Visual Studio Code
- Node.js
- Git / GitHub
- Postman
- Navicat / DBeaver
- draw.io

## 4. 系统架构

系统采用 B/S 架构、前后端分离模式及单体应用架构。

前端负责页面展示和用户交互，后端负责业务逻辑、身份认证及数据处理，数据库负责业务数据的持久化存储。前后端通过 RESTful API 进行通信，统一采用 JSON 格式交换数据。

```mermaid
flowchart TD
    A[用户 / 管理员] --> B[Web 浏览器]
    B --> C[Vue 3 + Element Plus]
    C <-->|RESTful API / JSON| D[Spring Boot]
    subgraph Backend[后端服务]
        D --> E[Controller 控制层]
        E --> F[Service 业务逻辑层]
        F --> G[Mapper 数据访问层]
    end
    G <-->|SQL / JDBC| H[(MySQL)]
```

后端采用经典的三层架构：

- Controller：负责请求接收、参数校验及响应处理。
- Service：负责业务逻辑实现及事务管理。
- Mapper：负责数据库访问及数据持久化。

## 5. 功能模块

### 5.1 用户端

- 用户注册与登录
- 个人信息管理
- 车票信息综合查询
- 列车类型及价格筛选
- 车票预订与购买
- 模拟支付
- 个人订单查询
- 退票及模拟退款

### 5.2 管理端

- 用户信息管理
- 车站信息管理
- 列车信息管理
- 发车计划管理
- 车票价格及库存管理
- 订单信息管理
- 业务数据统计（可选）

### 5.3 系统功能结构

```mermaid
flowchart TD
    A[车票预订系统]
    A --> B[用户端]
    A --> C[管理端]

    B --> B1[注册与登录]
    B --> B2[车票综合查询]
    B --> B3[车票预订与购买]
    B --> B4[退票服务]
    B --> B5[个人订单管理]
    B --> B6[个人信息管理]

    C --> C1[用户管理]
    C --> C2[车站管理]
    C --> C3[列车管理]
    C --> C4[发车计划管理]
    C --> C5[车票库存管理]
    C --> C6[订单管理]
```

## 6. 数据库设计

系统计划设置以下核心数据表，具体字段及约束将在详细设计阶段确定。

| 数据表 | 说明 |
| --- | --- |
| `sys_user` | 用户信息表 |
| `station` | 车站信息表 |
| `train` | 列车信息表 |
| `train_schedule` | 发车计划表 |
| `ticket_inventory` | 车票库存表 |
| `ticket_order` | 车票订单表 |
| `refund_record` | 退票记录表 |

数据库设计遵循关系数据库设计规范，通过主键、外键、唯一约束、索引及事务管理等机制保证数据的完整性和一致性。

## 7. 项目目录结构

以下为项目规划目录，实际结构以开发过程中的工程文件为准。

```text
se-train-ticket/
├── backend/              # Spring Boot 后端工程
│   ├── src/
│   └── pom.xml
│
├── frontend/             # Vue 前端工程
│   ├── src/
│   └── package.json
│
├── database/             # 数据库相关文件
│   ├── schema.sql        # 数据库初始化脚本
│   └── seed.sql          # 初始测试数据
│
├── docs/                 # 软件工程设计文档
│
├── .gitignore
└── README.md
```

## 8. 开发计划

项目遵循软件工程开发流程，以需求分析和系统设计为基础，采用分阶段、迭代式的开发方式。

- [ ] 第一阶段：需求分析与可行性分析
- [ ] 第二阶段：系统总体设计与详细设计
- [ ] 第三阶段：数据库设计与开发环境搭建
- [ ] 第四阶段：后端基础框架及业务功能实现
- [ ] 第五阶段：前端页面及交互功能实现
- [ ] 第六阶段：前后端接口联调
- [ ] 第七阶段：系统测试与缺陷修复
- [ ] 第八阶段：课程设计报告编写及答辩准备

## 9. 软件工程文档

项目开发过程中计划完成以下相关文档及设计图表：

- 课程设计任务书
- 课程设计方案
- 需求规格说明书
- 系统用例图
- 数据流图（DFD）
- 数据字典
- 系统总体架构图
- 系统功能结构图
- 数据库 E-R 图
- 数据库表结构设计
- UML 类图
- UML 顺序图
- UML 状态图
- 核心业务流程图
- 软件测试用例及测试报告
- 系统部署与运行说明
- 课程设计报告

相关文档统一存放于 `docs/` 目录。

## 10. 开发环境与运行方式

### 10.1 环境要求

- JDK 17
- Maven 3.x
- Node.js 22 LTS
- MySQL 8.0
- Git

### 10.2 获取项目

```bash
git clone https://github.com/MengXJ0410/se-train-ticket.git
cd se-train-ticket
```

### 10.3 初始化数据库

待数据库设计及初始化脚本完成后，执行 `database/` 目录下的 SQL 脚本，并配置后端数据库连接信息。

### 10.4 启动后端

后端工程搭建完成后，预计通过以下方式启动：

```bash
cd backend
mvn spring-boot:run
```

### 10.5 启动前端

前端工程搭建完成后，预计通过以下方式启动：

```bash
cd frontend
npm install
npm run dev
```

具体服务端口、数据库配置及部署方式将在工程搭建完成后更新。

## 11. 开发规范

### 11.1 代码规范

- 遵循 Java 及 JavaScript 通用编码规范。
- 保持代码结构清晰、命名统一。
- 遵循高内聚、低耦合的模块化设计原则。
- 关键业务逻辑应具有必要的注释。
- 禁止将数据库密码、密钥等敏感信息提交至仓库。
- 涉及订单与库存变更的业务操作必须保证事务一致性。

### 11.2 Git 分支管理

| 分支 | 用途 |
| --- | --- |
| `main` | 主分支，保存稳定版本 |
| `develop` | 开发集成分支 |
| `feature/*` | 功能开发分支 |
| `fix/*` | 缺陷修复分支 |
| `docs/*` | 文档编写分支 |

### 11.3 Git 提交规范

建议采用 Conventional Commits 提交规范。

| 类型 | 说明 |
| --- | --- |
| `feat` | 新增功能 |
| `fix` | 修复缺陷 |
| `docs` | 修改文档 |
| `style` | 调整代码格式 |
| `refactor` | 代码重构 |
| `test` | 新增或修改测试 |
| `chore` | 工程配置及其他维护工作 |

提交示例：

```text
feat: 实现用户注册与登录功能
feat: 实现车票综合查询功能
fix: 修复重复退票导致的库存异常
docs: 完善数据库设计文档
test: 添加购票业务测试用例
chore: 初始化 Spring Boot 工程
```

## 12. 项目范围说明

本项目为软件工程课程设计项目，主要用于教学实践及软件工程开发流程验证。

- 使用本地模拟列车及车票数据。
- 不接入铁路 12306 实际业务接口。
- 支付与退款均采用模拟方式，不涉及真实资金交易。
- 按列车席别管理车票库存，暂不实现复杂的座位分配算法。
- 暂不实现候补购票、改签及中途站点区间售票等扩展业务。
- 不引入微服务、分布式消息队列等超出项目规模的技术架构。

## 13. 项目信息

| 项目 | 内容 |
| --- | --- |
| 学校 | 中国计量大学 |
| 学院 | 信息工程学院 |
| 课程 | 软件工程课程设计 |
| 学年 | 2026—2027 学年第 1 学期 |
| 项目名称 | 车票预订系统 |
| 指导教师 | 张兆娟 |
| 课程设计时间 | 2026 年 12 月 21 日—12 月 24 日 |
| 项目仓库 | [se-train-ticket](https://github.com/MengXJ0410/se-train-ticket) |

## 14. 参考资料

- [Spring Boot 官方文档](https://docs.spring.io/spring-boot/)
- [Spring Security 官方文档](https://docs.spring.io/spring-security/reference/)
- [MyBatis 官方中文文档](https://mybatis.org/mybatis-3/zh_CN/index.html)
- [Vue 官方中文文档](https://cn.vuejs.org/)
- [Element Plus 官方文档](https://element-plus.org/zh-CN/)
- [MySQL 官方文档](https://dev.mysql.com/doc/)
- [中国铁路 12306](https://www.12306.cn/)
- [Conventional Commits](https://www.conventionalcommits.org/zh-hans/v1.0.0/)

---

本项目仅用于软件工程课程设计、学习交流及教学实践，与中国铁路 12306 官方系统无关。
