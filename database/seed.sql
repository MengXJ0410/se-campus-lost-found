-- ============================================================
-- 量寻失物招领 · 校园失物招领系统 演示数据脚本（MySQL 8.0）
-- 依赖 schema.sql；演示数据仅保留用户本人上传的两条带实拍图信息
-- 示例账号：姓名 孟鑫杰，男，大三，计算机科学与技术4班，学号 2400303409
--           账号 1145141919810 / 密码 123456
-- 其他账号：管理员 admin / Admin@123；普通用户 alice、bob、charlie / User@123
-- ============================================================

USE campus_lost_found;

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 用户数据（BCrypt 加密）
-- ------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, phone, gender, grade, major, class_name, student_no, role, status, created_at, updated_at) VALUES
(1, 'admin',         '$2b$10$ht7lT1PdVVuqpbOogGR1xucgJZ5WW34/0QL964qAKpdJfxj98lgBu', '系统管理员', '13800000000', '保密', NULL, NULL, NULL, NULL, 'ADMIN', 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(2, '1145141919810', '$2b$10$7k3v/./O04nfcvC2eJEOGu08wqONpVzJ/lwMwrzwncDH82aH3jbmW', '孟鑫杰',     '13812345678', '男', '大三', '计算机科学与技术', '4班', '2400303409', 'USER',  1, DATE_SUB(NOW(), INTERVAL 40 DAY), DATE_SUB(NOW(), INTERVAL 40 DAY)),
(3, 'alice',         '$2b$10$K6doZG58pySmRErcRbTyge5BsYrU0yKGZaTwVg0kWCdak/3q1i3rq', '李思琪',     '13923456789', '女', '大三', '计算机科学与技术', '2班', '2400303201', 'USER',  1, DATE_SUB(NOW(), INTERVAL 35 DAY), DATE_SUB(NOW(), INTERVAL 35 DAY)),
(4, 'bob',           '$2b$10$K6doZG58pySmRErcRbTyge5BsYrU0yKGZaTwVg0kWCdak/3q1i3rq', '王浩然',     '13734567890', '男', '大三', '计算机科学与技术', '4班', '2400303412', 'USER',  1, DATE_SUB(NOW(), INTERVAL 30 DAY), DATE_SUB(NOW(), INTERVAL 30 DAY)),
(5, 'charlie',       '$2b$10$K6doZG58pySmRErcRbTyge5BsYrU0yKGZaTwVg0kWCdak/3q1i3rq', '陈雨桐',     '13645678901', '女', '大三', '计算机科学与技术', '1班', '2400303108', 'USER',  1, DATE_SUB(NOW(), INTERVAL 25 DAY), DATE_SUB(NOW(), INTERVAL 25 DAY));

-- ------------------------------------------------------------
-- 2. 物品分类
-- ------------------------------------------------------------
INSERT INTO category (id, name, sort_order, status, created_at, updated_at) VALUES
(1, '证件卡片', 1, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(2, '电子产品', 2, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(3, '书籍资料', 3, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(4, '钥匙锁具', 4, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(5, '雨伞水杯', 5, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(6, '衣物配饰', 6, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(7, '其他物品', 7, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY));

-- ------------------------------------------------------------
-- 3. 校园地点
-- ------------------------------------------------------------
INSERT INTO campus_location (id, name, area, sort_order, status, created_at, updated_at) VALUES
(1,  '图书馆',       '教学区',     1,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(2,  '第一教学楼',   '教学区',     2,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(3,  '第二教学楼',   '教学区',     3,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(4,  '第一食堂',     '生活区',     4,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(5,  '第二食堂',     '生活区',     5,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(6,  '东区宿舍',     '生活区',     6,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(7,  '西区宿舍',     '生活区',     7,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(8,  '体育馆',       '运动区',     8,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(9,  '操场',         '运动区',     9,  1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(10, '校园快递驿站', '公共服务区', 10, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(11, '实验室619',     '教学区',     11, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY)),
(12, '教室621',       '教学区',     12, 1, DATE_SUB(NOW(), INTERVAL 45 DAY), DATE_SUB(NOW(), INTERVAL 45 DAY));

-- ------------------------------------------------------------
-- 4. 失物/招领信息：仅保留用户本人上传的两条带实拍图信息
-- ------------------------------------------------------------
INSERT INTO item_post (id, post_type, title, description, category_id, location_id, place_detail, event_time, publisher_id, cover_image, status, audit_remark, view_count, created_at, updated_at) VALUES
(1, 'FOUND', '实验室619倒数第三排捡到小米充电宝',
 '在实验室619倒数第三排座位捡到一只白色小米充电宝，机身正面印有 xiaomi 标识，自带一根灰色短数据线，外壳有轻微使用痕迹。已原样保持在拾获位置附近，请失主描述充电宝容量与外观细节后提交认领申请。',
 2, 11, '实验室619倒数第三排', DATE_SUB(NOW(), INTERVAL 1 HOUR), 2, '/uploads/images/seed-xiaomi-powerbank-619.jpg', 'PUBLISHED', NULL, 21, DATE_SUB(NOW(), INTERVAL 55 MINUTE), DATE_SUB(NOW(), INTERVAL 55 MINUTE)),
(2, 'FOUND', '教室621窗台上捡到 OPPO 蓝牙耳机',
 '在教室621窗台上捡到白色 OPPO 蓝牙耳机充电盒一只，盒盖正面印有 oppo 标识，底部可见充电接口与指示灯孔。耳机盒暂由拾获者妥善保管，请失主说明耳机型号、丢失时间及盒身特征后提交认领申请。',
 2, 12, '教室621窗台', DATE_SUB(NOW(), INTERVAL 30 MINUTE), 2, '/uploads/images/seed-oppo-earbuds-621.jpg', 'PUBLISHED', NULL, 18, DATE_SUB(NOW(), INTERVAL 25 MINUTE), DATE_SUB(NOW(), INTERVAL 25 MINUTE));

-- 信息图片：两条演示信息各对应一张用户提供的真实失物实拍图
INSERT INTO item_image (id, post_id, image_url, sort_order, created_at) VALUES
(1, 1, '/uploads/images/seed-xiaomi-powerbank-619.jpg', 0, DATE_SUB(NOW(), INTERVAL 55 MINUTE)),
(2, 2, '/uploads/images/seed-oppo-earbuds-621.jpg', 0, DATE_SUB(NOW(), INTERVAL 25 MINUTE));
