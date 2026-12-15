-- ============================================================
-- 车票预订系统 数据库结构初始化脚本（MySQL 8.0）
-- 执行后所有业务表将被重建，请勿在生产环境直接执行
-- ============================================================

CREATE DATABASE IF NOT EXISTS se_train_ticket
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE se_train_ticket;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS refund_record;
DROP TABLE IF EXISTS order_passenger;
DROP TABLE IF EXISTS ticket_order;
DROP TABLE IF EXISTS ticket_inventory;
DROP TABLE IF EXISTS train_schedule;
DROP TABLE IF EXISTS train_seat;
DROP TABLE IF EXISTS train;
DROP TABLE IF EXISTS station;
DROP TABLE IF EXISTS sys_user;

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 1. 用户表
-- ------------------------------------------------------------
CREATE TABLE sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username      VARCHAR(32)  NOT NULL COMMENT '登录用户名',
    password      VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
    real_name     VARCHAR(50)  NOT NULL COMMENT '真实姓名',
    phone         VARCHAR(20)  NULL COMMENT '手机号',
    email         VARCHAR(100) NULL COMMENT '电子邮箱',
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户，ADMIN-管理员',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
    last_login_at DATETIME     NULL COMMENT '最后登录时间',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_role_status (role, status),
    CONSTRAINT chk_user_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT chk_user_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户信息表';

-- ------------------------------------------------------------
-- 2. 车站表
-- ------------------------------------------------------------
CREATE TABLE station (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '车站ID',
    code        VARCHAR(16) NOT NULL COMMENT '车站电报码',
    name        VARCHAR(50) NOT NULL COMMENT '车站名称',
    city        VARCHAR(50) NOT NULL COMMENT '所在城市',
    province    VARCHAR(50) NOT NULL COMMENT '所在省份',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_station_code (code),
    UNIQUE KEY uk_station_name (name),
    KEY idx_station_city (city),
    CONSTRAINT chk_station_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '车站信息表';

-- ------------------------------------------------------------
-- 3. 列车表（列车基础模板）
-- ------------------------------------------------------------
CREATE TABLE train (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '列车ID',
    train_no          VARCHAR(16) NOT NULL COMMENT '车次，如 G101',
    train_type        VARCHAR(20) NOT NULL COMMENT '列车类型：HIGH_SPEED/INTERCITY/BULLET/DIRECT/EXPRESS/FAST',
    start_station_id  BIGINT      NOT NULL COMMENT '始发站ID',
    end_station_id    BIGINT      NOT NULL COMMENT '终到站ID',
    depart_time       TIME        NOT NULL COMMENT '始发时刻',
    arrive_time       TIME        NOT NULL COMMENT '终到时刻',
    arrive_day_offset TINYINT     NOT NULL DEFAULT 0 COMMENT '到达日期偏移天数：0-当日，1-次日',
    duration_minutes  INT         NOT NULL COMMENT '运行时长（分钟）',
    status            TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    created_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_train_no (train_no),
    KEY idx_train_type (train_type),
    KEY idx_train_route (start_station_id, end_station_id),
    CONSTRAINT fk_train_start_station FOREIGN KEY (start_station_id) REFERENCES station (id),
    CONSTRAINT fk_train_end_station FOREIGN KEY (end_station_id) REFERENCES station (id),
    CONSTRAINT chk_train_type CHECK (train_type IN ('HIGH_SPEED', 'INTERCITY', 'BULLET', 'DIRECT', 'EXPRESS', 'FAST')),
    CONSTRAINT chk_train_day_offset CHECK (arrive_day_offset IN (0, 1)),
    CONSTRAINT chk_train_duration CHECK (duration_minutes > 0),
    CONSTRAINT chk_train_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_train_stations CHECK (start_station_id <> end_station_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '列车信息表';

-- ------------------------------------------------------------
-- 4. 列车席别配置表（新建发车计划时作为价格与库存模板）
-- ------------------------------------------------------------
CREATE TABLE train_seat (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '席别配置ID',
    train_id      BIGINT        NOT NULL COMMENT '列车ID',
    seat_type     VARCHAR(20)   NOT NULL COMMENT '席别：BUSINESS_CLASS/FIRST_CLASS/SECOND_CLASS/SOFT_SLEEPER/HARD_SLEEPER/HARD_SEAT',
    price         DECIMAL(10,2) NOT NULL COMMENT '基准票价',
    default_stock INT           NOT NULL COMMENT '默认库存',
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_train_seat (train_id, seat_type),
    CONSTRAINT fk_train_seat_train FOREIGN KEY (train_id) REFERENCES train (id) ON DELETE CASCADE,
    CONSTRAINT chk_train_seat_type CHECK (seat_type IN ('BUSINESS_CLASS', 'FIRST_CLASS', 'SECOND_CLASS', 'SOFT_SLEEPER', 'HARD_SLEEPER', 'HARD_SEAT')),
    CONSTRAINT chk_train_seat_price CHECK (price > 0),
    CONSTRAINT chk_train_seat_stock CHECK (default_stock >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '列车席别配置表';

-- ------------------------------------------------------------
-- 5. 发车计划表（保存开行时的列车与时刻快照）
-- ------------------------------------------------------------
CREATE TABLE train_schedule (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '发车计划ID',
    train_id          BIGINT      NOT NULL COMMENT '来源列车ID',
    train_no          VARCHAR(16) NOT NULL COMMENT '车次快照',
    train_type        VARCHAR(20) NOT NULL COMMENT '列车类型快照',
    start_station_id  BIGINT      NOT NULL COMMENT '始发站ID',
    end_station_id    BIGINT      NOT NULL COMMENT '终到站ID',
    depart_datetime   DATETIME    NOT NULL COMMENT '发车日期时间',
    arrive_datetime   DATETIME    NOT NULL COMMENT '到达日期时间',
    status            VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT '状态：OPEN-售票中，SUSPENDED-停售，CANCELLED-停运',
    created_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_schedule_train_depart (train_id, depart_datetime),
    KEY idx_schedule_route_time (start_station_id, end_station_id, depart_datetime),
    KEY idx_schedule_status_time (status, depart_datetime),
    KEY idx_schedule_depart (depart_datetime),
    CONSTRAINT fk_schedule_train FOREIGN KEY (train_id) REFERENCES train (id),
    CONSTRAINT fk_schedule_start_station FOREIGN KEY (start_station_id) REFERENCES station (id),
    CONSTRAINT fk_schedule_end_station FOREIGN KEY (end_station_id) REFERENCES station (id),
    CONSTRAINT chk_schedule_status CHECK (status IN ('OPEN', 'SUSPENDED', 'CANCELLED')),
    CONSTRAINT chk_schedule_time CHECK (arrive_datetime > depart_datetime)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '发车计划表';

-- ------------------------------------------------------------
-- 6. 车票库存表（发车计划 × 席别）
-- ------------------------------------------------------------
CREATE TABLE ticket_inventory (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '库存ID',
    schedule_id     BIGINT        NOT NULL COMMENT '发车计划ID',
    seat_type       VARCHAR(20)   NOT NULL COMMENT '席别',
    price           DECIMAL(10,2) NOT NULL COMMENT '票价',
    total_stock     INT           NOT NULL COMMENT '总库存（定员）',
    available_stock INT           NOT NULL COMMENT '可用库存',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_inventory_schedule_seat (schedule_id, seat_type),
    KEY idx_inventory_schedule (schedule_id),
    CONSTRAINT fk_inventory_schedule FOREIGN KEY (schedule_id) REFERENCES train_schedule (id) ON DELETE CASCADE,
    CONSTRAINT chk_inventory_seat_type CHECK (seat_type IN ('BUSINESS_CLASS', 'FIRST_CLASS', 'SECOND_CLASS', 'SOFT_SLEEPER', 'HARD_SLEEPER', 'HARD_SEAT')),
    CONSTRAINT chk_inventory_price CHECK (price > 0),
    CONSTRAINT chk_inventory_stock CHECK (total_stock >= 0 AND available_stock >= 0 AND available_stock <= total_stock)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '车票库存表';

-- ------------------------------------------------------------
-- 7. 车票订单表
--    状态机：PENDING_PAYMENT -> PAID -> REFUNDED
--            PENDING_PAYMENT -> CANCELLED
-- ------------------------------------------------------------
CREATE TABLE ticket_order (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    order_no        VARCHAR(40)   NOT NULL COMMENT '订单号',
    user_id         BIGINT        NOT NULL COMMENT '下单用户ID',
    schedule_id     BIGINT        NOT NULL COMMENT '发车计划ID',
    inventory_id    BIGINT        NOT NULL COMMENT '库存ID',
    seat_type       VARCHAR(20)   NOT NULL COMMENT '席别（下单快照）',
    unit_price      DECIMAL(10,2) NOT NULL COMMENT '单价（下单快照）',
    quantity        INT           NOT NULL COMMENT '票数',
    total_amount    DECIMAL(10,2) NOT NULL COMMENT '订单总额',
    contact_phone   VARCHAR(20)   NOT NULL COMMENT '联系电话',
    status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态',
    payment_method  VARCHAR(20)   NULL COMMENT '模拟支付方式：ALIPAY/WECHAT/BANK_CARD',
    pay_deadline    DATETIME      NOT NULL COMMENT '支付截止时间',
    pay_time        DATETIME      NULL COMMENT '支付时间',
    cancel_time     DATETIME      NULL COMMENT '取消时间',
    refund_time     DATETIME      NULL COMMENT '退票时间',
    refund_amount   DECIMAL(10,2) NULL COMMENT '实际退款金额',
    refund_fee      DECIMAL(10,2) NULL COMMENT '退票手续费',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_order_user_status (user_id, status),
    KEY idx_order_schedule (schedule_id),
    KEY idx_order_inventory_status (inventory_id, status),
    KEY idx_order_status_deadline (status, pay_deadline),
    KEY idx_order_created (created_at),
    CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_order_schedule FOREIGN KEY (schedule_id) REFERENCES train_schedule (id),
    CONSTRAINT fk_order_inventory FOREIGN KEY (inventory_id) REFERENCES ticket_inventory (id),
    CONSTRAINT chk_order_status CHECK (status IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED', 'REFUNDED')),
    CONSTRAINT chk_order_quantity CHECK (quantity >= 1 AND quantity <= 4),
    CONSTRAINT chk_order_amount CHECK (unit_price > 0 AND total_amount = unit_price * quantity)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '车票订单表';

-- ------------------------------------------------------------
-- 8. 订单乘车人表
-- ------------------------------------------------------------
CREATE TABLE order_passenger (
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '乘车人ID',
    order_id       BIGINT      NOT NULL COMMENT '订单ID',
    passenger_name VARCHAR(50) NOT NULL COMMENT '乘车人姓名',
    id_card        VARCHAR(18) NOT NULL COMMENT '身份证号',
    created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_passenger_order_idcard (order_id, id_card),
    KEY idx_passenger_order (order_id),
    CONSTRAINT fk_passenger_order FOREIGN KEY (order_id) REFERENCES ticket_order (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单乘车人表';

-- ------------------------------------------------------------
-- 9. 退票记录表（order_id 唯一约束防止重复退票）
-- ------------------------------------------------------------
CREATE TABLE refund_record (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '退票记录ID',
    refund_no     VARCHAR(40)   NOT NULL COMMENT '退款单号',
    order_id      BIGINT        NOT NULL COMMENT '订单ID',
    user_id       BIGINT        NOT NULL COMMENT '用户ID',
    refund_amount DECIMAL(10,2) NOT NULL COMMENT '实际退款金额',
    fee_amount    DECIMAL(10,2) NOT NULL COMMENT '手续费',
    reason        VARCHAR(200)  NULL COMMENT '退票原因',
    status        VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS' COMMENT '退款状态：SUCCESS-已退款',
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '退票时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_no (refund_no),
    UNIQUE KEY uk_refund_order (order_id),
    KEY idx_refund_user (user_id),
    KEY idx_refund_created (created_at),
    CONSTRAINT fk_refund_order FOREIGN KEY (order_id) REFERENCES ticket_order (id),
    CONSTRAINT fk_refund_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT chk_refund_status CHECK (status IN ('SUCCESS')),
    CONSTRAINT chk_refund_amount CHECK (refund_amount >= 0 AND fee_amount >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '退票记录表';
