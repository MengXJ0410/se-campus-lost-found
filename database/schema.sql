-- ============================================================
-- 量寻失物招领 · 校园失物招领系统 数据库结构初始化脚本（MySQL 8.0）
-- 执行后所有业务表将被重建，请勿在生产环境直接执行
-- ============================================================

CREATE DATABASE IF NOT EXISTS campus_lost_found
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE campus_lost_found;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS claim_application;
DROP TABLE IF EXISTS item_image;
DROP TABLE IF EXISTS item_post;
DROP TABLE IF EXISTS campus_location;
DROP TABLE IF EXISTS category;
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
    gender        VARCHAR(10)  NULL COMMENT '性别：男/女/保密',
    grade         VARCHAR(20)  NULL COMMENT '年级，如 大三',
    major         VARCHAR(50)  NULL COMMENT '专业，如 计算机科学与技术',
    class_name    VARCHAR(20)  NULL COMMENT '班级，如 4班',
    student_no    VARCHAR(20)  NULL COMMENT '学号',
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
-- 2. 物品分类表
-- ------------------------------------------------------------
CREATE TABLE category (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    name       VARCHAR(50) NOT NULL COMMENT '分类名称',
    sort_order INT         NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    status     TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_name (name),
    KEY idx_category_status_sort (status, sort_order),
    CONSTRAINT chk_category_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_category_sort CHECK (sort_order >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '物品分类表';

-- ------------------------------------------------------------
-- 3. 校园地点表
-- ------------------------------------------------------------
CREATE TABLE campus_location (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '地点ID',
    name       VARCHAR(50) NOT NULL COMMENT '地点名称',
    area       VARCHAR(50) NOT NULL COMMENT '所属区域：教学区/生活区/运动区/公共服务区等',
    sort_order INT         NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    status     TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_location_name (name),
    KEY idx_location_status_sort (status, sort_order),
    KEY idx_location_area (area),
    CONSTRAINT chk_location_status CHECK (status IN (0, 1)),
    CONSTRAINT chk_location_sort CHECK (sort_order >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '校园地点表';

-- ------------------------------------------------------------
-- 4. 失物/招领信息表
--    post_type：LOST-寻物启事，FOUND-失物招领
--    状态机：PENDING_REVIEW -> PUBLISHED -> RESERVED -> COMPLETED
--            PENDING_REVIEW -> REJECTED；PUBLISHED -> OFF_SHELF
-- ------------------------------------------------------------
CREATE TABLE item_post (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '信息ID',
    post_type    VARCHAR(10)  NOT NULL COMMENT '类型：LOST-寻物启事，FOUND-失物招领',
    title        VARCHAR(100) NOT NULL COMMENT '标题',
    description  TEXT         NOT NULL COMMENT '物品描述/经过说明',
    category_id  BIGINT       NOT NULL COMMENT '物品分类ID',
    location_id  BIGINT       NOT NULL COMMENT '校园地点ID',
    place_detail VARCHAR(100) NULL COMMENT '具体位置补充，如教学楼教室号',
    event_time   DATETIME     NOT NULL COMMENT '丢失/拾获时间',
    publisher_id BIGINT       NOT NULL COMMENT '发布者用户ID',
    cover_image  VARCHAR(255) NULL COMMENT '封面图地址',
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT '状态',
    audit_remark VARCHAR(200) NULL COMMENT '审核/下架备注',
    view_count   INT          NOT NULL DEFAULT 0 COMMENT '浏览次数',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_post_status_type (status, post_type),
    KEY idx_post_category_status (category_id, status),
    KEY idx_post_location_status (location_id, status),
    KEY idx_post_publisher_status (publisher_id, status),
    KEY idx_post_event_time (event_time),
    KEY idx_post_created (created_at),
    CONSTRAINT fk_post_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT fk_post_location FOREIGN KEY (location_id) REFERENCES campus_location (id),
    CONSTRAINT fk_post_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user (id),
    CONSTRAINT chk_post_type CHECK (post_type IN ('LOST', 'FOUND')),
    CONSTRAINT chk_post_status CHECK (status IN ('PENDING_REVIEW', 'PUBLISHED', 'RESERVED', 'COMPLETED', 'REJECTED', 'OFF_SHELF')),
    CONSTRAINT chk_post_view_count CHECK (view_count >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '失物/招领信息表';

-- ------------------------------------------------------------
-- 5. 信息图片表
-- ------------------------------------------------------------
CREATE TABLE item_image (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '图片ID',
    post_id    BIGINT       NOT NULL COMMENT '信息ID',
    image_url  VARCHAR(255) NOT NULL COMMENT '图片地址',
    sort_order INT          NOT NULL DEFAULT 0 COMMENT '排序值',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_image_post (post_id),
    CONSTRAINT fk_image_post FOREIGN KEY (post_id) REFERENCES item_post (id) ON DELETE CASCADE,
    CONSTRAINT chk_image_sort CHECK (sort_order >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '信息图片表';

-- ------------------------------------------------------------
-- 6. 认领申请表
--    状态机：PENDING -> APPROVED -> COMPLETED
--            PENDING -> REJECTED；PENDING/APPROVED -> CANCELLED
-- ------------------------------------------------------------
CREATE TABLE claim_application (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '认领申请ID',
    claim_no          VARCHAR(40)   NOT NULL COMMENT '申请编号',
    post_id           BIGINT        NOT NULL COMMENT '信息ID',
    claimant_id       BIGINT        NOT NULL COMMENT '申请人用户ID',
    publisher_id      BIGINT        NOT NULL COMMENT '发布者用户ID（快照）',
    proof_description VARCHAR(1000) NOT NULL COMMENT '物品归属证明/特征描述',
    contact_phone     VARCHAR(20)   NOT NULL COMMENT '申请人联系电话',
    status            VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/APPROVED/REJECTED/CANCELLED/COMPLETED',
    review_remark     VARCHAR(200)  NULL COMMENT '审核/驳回/取消备注',
    reviewed_at       DATETIME      NULL COMMENT '审核时间',
    cancelled_at      DATETIME      NULL COMMENT '撤销时间',
    handover_time     DATETIME      NULL COMMENT '物品交接完成时间',
    handover_remark   VARCHAR(200)  NULL COMMENT '交接备注',
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_claim_no (claim_no),
    KEY idx_claim_post_status (post_id, status),
    KEY idx_claim_claimant_status (claimant_id, status),
    KEY idx_claim_publisher_status (publisher_id, status),
    KEY idx_claim_created (created_at),
    CONSTRAINT fk_claim_post FOREIGN KEY (post_id) REFERENCES item_post (id),
    CONSTRAINT fk_claim_claimant FOREIGN KEY (claimant_id) REFERENCES sys_user (id),
    CONSTRAINT fk_claim_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user (id),
    CONSTRAINT chk_claim_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED')),
    CONSTRAINT chk_claim_not_self CHECK (claimant_id <> publisher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '认领申请表';

-- ------------------------------------------------------------
-- 7. 站内通知表
-- ------------------------------------------------------------
CREATE TABLE notification (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    user_id      BIGINT       NOT NULL COMMENT '接收用户ID',
    type         VARCHAR(40)  NOT NULL COMMENT '通知类型',
    title        VARCHAR(100) NOT NULL COMMENT '通知标题',
    content      VARCHAR(500) NOT NULL COMMENT '通知内容',
    related_type VARCHAR(20)  NULL COMMENT '关联对象类型：POST/CLAIM',
    related_id   BIGINT       NULL COMMENT '关联对象ID',
    is_read      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读：0-未读，1-已读',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_notification_user_read (user_id, is_read, created_at),
    KEY idx_notification_created (created_at),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT chk_notification_read CHECK (is_read IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内通知表';
