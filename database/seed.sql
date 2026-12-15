-- ============================================================
-- 车票预订系统 模拟业务数据脚本（MySQL 8.0）
-- 依赖 schema.sql，执行后会产生可随当前日期滚动的发车计划
-- 演示账号：
--   管理员  admin    / Admin@123
--   普通用户 demo    / User@123  （另有 alice、bob、charlie，密码均为 User@123）
-- ============================================================

USE se_train_ticket;

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 用户数据（BCrypt 加密）
-- ------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, phone, email, role, status, created_at, updated_at) VALUES
(1, 'admin',   '$2b$10$ht7lT1PdVVuqpbOogGR1xucgJZ5WW34/0QL964qAKpdJfxj98lgBu', '系统管理员', '13800000000', 'admin@trainticket.local', 'ADMIN', 1, DATE_SUB(NOW(), INTERVAL 30 DAY), DATE_SUB(NOW(), INTERVAL 30 DAY)),
(2, 'demo',    '$2b$10$K6doZG58pySmRErcRbTyge5BsYrU0yKGZaTwVg0kWCdak/3q1i3rq', '张小明',     '13812345678', 'demo@example.com',       'USER',  1, DATE_SUB(NOW(), INTERVAL 20 DAY), DATE_SUB(NOW(), INTERVAL 20 DAY)),
(3, 'alice',   '$2b$10$K6doZG58pySmRErcRbTyge5BsYrU0yKGZaTwVg0kWCdak/3q1i3rq', '李思琪',     '13923456789', 'alice@example.com',      'USER',  1, DATE_SUB(NOW(), INTERVAL 18 DAY), DATE_SUB(NOW(), INTERVAL 18 DAY)),
(4, 'bob',     '$2b$10$K6doZG58pySmRErcRbTyge5BsYrU0yKGZaTwVg0kWCdak/3q1i3rq', '王浩然',     '13734567890', 'bob@example.com',        'USER',  1, DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 12 DAY)),
(5, 'charlie', '$2b$10$K6doZG58pySmRErcRbTyge5BsYrU0yKGZaTwVg0kWCdak/3q1i3rq', '陈雨桐',     '13645678901', 'charlie@example.com',    'USER',  1, DATE_SUB(NOW(), INTERVAL 9 DAY),  DATE_SUB(NOW(), INTERVAL 9 DAY));

-- ------------------------------------------------------------
-- 2. 车站数据
-- ------------------------------------------------------------
INSERT INTO station (id, code, name, city, province, status) VALUES
(1,  'BJN', '北京南', '北京', '北京市', 1),
(2,  'SHH', '上海虹桥', '上海', '上海市', 1),
(3,  'HZH', '杭州东', '杭州', '浙江省', 1),
(4,  'NJN', '南京南', '南京', '江苏省', 1),
(5,  'GZN', '广州南', '广州', '广东省', 1),
(6,  'SZN', '深圳北', '深圳', '广东省', 1),
(7,  'CDD', '成都东', '成都', '四川省', 1),
(8,  'WUH', '武汉', '武汉', '湖北省', 1),
(9,  'XAB', '西安北', '西安', '陕西省', 1),
(10, 'CSN', '长沙南', '长沙', '湖南省', 1),
(11, 'SZH', '苏州', '苏州', '江苏省', 1),
(12, 'TJN', '天津南', '天津', '天津市', 1),
(13, 'HFN', '合肥南', '合肥', '安徽省', 1),
(14, 'NBP', '宁波', '宁波', '浙江省', 1),
(15, 'XMB', '厦门北', '厦门', '福建省', 1);

-- ------------------------------------------------------------
-- 3. 列车数据
-- ------------------------------------------------------------
INSERT INTO train (id, train_no, train_type, start_station_id, end_station_id, depart_time, arrive_time, arrive_day_offset, duration_minutes, status) VALUES
(1,  'G101',  'HIGH_SPEED', 1,  2,  '07:00:00', '11:28:00', 0, 268, 1),
(2,  'G103',  'HIGH_SPEED', 1,  2,  '09:00:00', '13:28:00', 0, 268, 1),
(3,  'G7301', 'HIGH_SPEED', 2,  3,  '08:10:00', '09:05:00', 0, 55,  1),
(4,  'G7501', 'HIGH_SPEED', 2,  4,  '10:00:00', '11:15:00', 0, 75,  1),
(5,  'G1001', 'HIGH_SPEED', 8,  5,  '08:30:00', '12:30:00', 0, 240, 1),
(6,  'G8501', 'HIGH_SPEED', 7,  9,  '09:20:00', '12:35:00', 0, 195, 1),
(7,  'G6001', 'HIGH_SPEED', 5,  6,  '07:40:00', '08:12:00', 0, 32,  1),
(8,  'D3125', 'BULLET',     4,  3,  '14:00:00', '15:25:00', 0, 85,  1),
(9,  'D2281', 'BULLET',     2,  15, '07:30:00', '13:45:00', 0, 375, 1),
(10, 'C7601', 'INTERCITY',  3,  14, '09:10:00', '10:05:00', 0, 55,  1),
(11, 'Z21',   'DIRECT',     1,  9,  '19:30:00', '07:45:00', 1, 735, 1),
(12, 'K105',  'FAST',       1,  13, '22:10:00', '09:20:00', 1, 670, 1),
(13, 'T109',  'EXPRESS',    12, 2,  '16:20:00', '07:10:00', 1, 890, 1),
(14, 'G7503', 'HIGH_SPEED', 11, 3,  '15:20:00', '16:40:00', 0, 80,  1),
(15, 'D3055', 'BULLET',     13, 8,  '11:25:00', '13:45:00', 0, 140, 1),
(16, 'G7011', 'HIGH_SPEED', 10, 5,  '13:00:00', '15:40:00', 0, 160, 1);

-- ------------------------------------------------------------
-- 4. 列车席别模板
-- ------------------------------------------------------------
INSERT INTO train_seat (train_id, seat_type, price, default_stock) VALUES
(1,  'BUSINESS_CLASS', 1748.50, 20), (1,  'FIRST_CLASS', 933.00, 60),  (1,  'SECOND_CLASS', 553.00, 420),
(2,  'BUSINESS_CLASS', 1748.50, 16), (2,  'FIRST_CLASS', 933.00, 48),  (2,  'SECOND_CLASS', 553.00, 380),
(3,  'BUSINESS_CLASS', 219.50, 12),  (3,  'FIRST_CLASS', 117.50, 32),  (3,  'SECOND_CLASS', 73.00, 260),
(4,  'BUSINESS_CLASS', 328.50, 12),  (4,  'FIRST_CLASS', 175.00, 36),  (4,  'SECOND_CLASS', 109.50, 280),
(5,  'BUSINESS_CLASS', 1198.50, 18), (5,  'FIRST_CLASS', 640.00, 50),  (5,  'SECOND_CLASS', 400.00, 360),
(6,  'BUSINESS_CLASS', 948.00, 15),  (6,  'FIRST_CLASS', 506.00, 40),  (6,  'SECOND_CLASS', 316.00, 300),
(7,  'BUSINESS_CLASS', 199.50, 10),  (7,  'FIRST_CLASS', 99.50, 30),   (7,  'SECOND_CLASS', 74.50, 260),
(8,  'FIRST_CLASS', 148.00, 24),     (8,  'SECOND_CLASS', 92.00, 180),
(9,  'FIRST_CLASS', 421.00, 30),     (9,  'SECOND_CLASS', 263.00, 260),
(10, 'FIRST_CLASS', 85.00, 24),      (10, 'SECOND_CLASS', 52.00, 160),
(11, 'SOFT_SLEEPER', 520.00, 24),    (11, 'HARD_SLEEPER', 330.00, 66),  (11, 'HARD_SEAT', 180.00, 200),
(12, 'HARD_SLEEPER', 240.00, 60),    (12, 'HARD_SEAT', 120.00, 180),
(13, 'SOFT_SLEEPER', 480.00, 20),    (13, 'HARD_SLEEPER', 300.00, 54),  (13, 'HARD_SEAT', 160.00, 160),
(14, 'BUSINESS_CLASS', 180.00, 8),   (14, 'FIRST_CLASS', 96.00, 24),    (14, 'SECOND_CLASS', 60.00, 180),
(15, 'FIRST_CLASS', 210.50, 20),     (15, 'SECOND_CLASS', 132.00, 160),
(16, 'BUSINESS_CLASS', 760.00, 12),  (16, 'FIRST_CLASS', 420.00, 36),   (16, 'SECOND_CLASS', 260.00, 280);

-- ------------------------------------------------------------
-- 5. 发车计划：每趟列车生成从今天起连续 14 天的计划
-- ------------------------------------------------------------
INSERT INTO train_schedule (train_id, train_no, train_type, start_station_id, end_station_id, depart_datetime, arrive_datetime, status)
WITH RECURSIVE days (n) AS (
    SELECT 0
    UNION ALL
    SELECT n + 1 FROM days WHERE n < 13
)
SELECT
    t.id,
    t.train_no,
    t.train_type,
    t.start_station_id,
    t.end_station_id,
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL d.n DAY), t.depart_time),
    TIMESTAMP(DATE_ADD(DATE_ADD(CURDATE(), INTERVAL d.n DAY), INTERVAL t.arrive_day_offset DAY), t.arrive_time),
    'OPEN'
FROM train t
CROSS JOIN days d
ORDER BY t.id, d.n;

-- ------------------------------------------------------------
-- 6. 每个发车计划按列车席别模板生成价格与库存
-- ------------------------------------------------------------
INSERT INTO ticket_inventory (schedule_id, seat_type, price, total_stock, available_stock)
SELECT s.id, ts.seat_type, ts.price, ts.default_stock, ts.default_stock
FROM train_schedule s
JOIN train_seat ts ON ts.train_id = s.train_id
ORDER BY s.id, ts.id;

-- ------------------------------------------------------------
-- 7. 示例订单（覆盖待支付、已支付、已取消、已退票状态）
-- ------------------------------------------------------------
-- 01 demo：G101 二等座，已支付
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, created_at, updated_at)
SELECT 'TTSEED00000001', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'PAID', 'ALIPAY',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 1 DAY),
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'G101'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 1 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'SECOND_CLASS'
WHERE u.username = 'demo';

-- 02 demo：G7301 一等座 2 张，已支付
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, created_at, updated_at)
SELECT 'TTSEED00000002', u.id, s.id, i.id, i.seat_type, i.price, 2, i.price * 2, u.phone, 'PAID', 'WECHAT',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 2 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 2 DAY),
       DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'G7301'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 2 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'FIRST_CLASS'
WHERE u.username = 'demo';

-- 03 alice：D2281 二等座，已支付
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, created_at, updated_at)
SELECT 'TTSEED00000003', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'PAID', 'BANK_CARD',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 3 DAY),
       DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'D2281'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 2 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'SECOND_CLASS'
WHERE u.username = 'alice';

-- 04 alice：C7601 二等座，已退票（手续费 5%）
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, refund_time, refund_amount, refund_fee, created_at, updated_at)
SELECT 'TTSEED00000004', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'REFUNDED', 'ALIPAY',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 4 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 4 DAY),
       DATE_SUB(NOW(), INTERVAL 1 DAY), i.price - ROUND(i.price * 0.05, 2), ROUND(i.price * 0.05, 2),
       DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'C7601'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 3 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'SECOND_CLASS'
WHERE u.username = 'alice';

-- 05 bob：G6001 二等座，待支付（尚未扣减库存，稍后统一扣减）
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, pay_deadline, created_at, updated_at)
SELECT 'TTSEED00000005', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'PENDING_PAYMENT',
       DATE_ADD(NOW(), INTERVAL 25 MINUTE), DATE_SUB(NOW(), INTERVAL 5 MINUTE), DATE_SUB(NOW(), INTERVAL 5 MINUTE)
FROM sys_user u
JOIN train t ON t.train_no = 'G6001'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 1 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'SECOND_CLASS'
WHERE u.username = 'bob';

-- 06 bob：Z21 硬卧，已取消
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, pay_deadline, cancel_time, created_at, updated_at)
SELECT 'TTSEED00000006', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'CANCELLED',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 30 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 10 MINUTE),
       DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 1 DAY), INTERVAL 10 MINUTE)
FROM sys_user u
JOIN train t ON t.train_no = 'Z21'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 4 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'HARD_SLEEPER'
WHERE u.username = 'bob';

-- 07 charlie：G1001 二等座 2 张，已支付
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, created_at, updated_at)
SELECT 'TTSEED00000007', u.id, s.id, i.id, i.seat_type, i.price, 2, i.price * 2, u.phone, 'PAID', 'WECHAT',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 3 DAY),
       DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'G1001'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 1 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'SECOND_CLASS'
WHERE u.username = 'charlie';

-- 08 charlie：G8501 一等座，已支付
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, created_at, updated_at)
SELECT 'TTSEED00000008', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'PAID', 'ALIPAY',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 5 DAY),
       DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'G8501'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 3 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'FIRST_CLASS'
WHERE u.username = 'charlie';

-- 09 demo：G7501 二等座，已退票（手续费 5%）
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, refund_time, refund_amount, refund_fee, created_at, updated_at)
SELECT 'TTSEED00000009', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'REFUNDED', 'WECHAT',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 6 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 6 DAY),
       DATE_SUB(NOW(), INTERVAL 2 DAY), i.price - ROUND(i.price * 0.05, 2), ROUND(i.price * 0.05, 2),
       DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'G7501'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 5 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'SECOND_CLASS'
WHERE u.username = 'demo';

-- 10 alice：G7011 商务座，已支付
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, created_at, updated_at)
SELECT 'TTSEED00000010', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'PAID', 'BANK_CARD',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 12 HOUR), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 12 HOUR),
       DATE_SUB(NOW(), INTERVAL 12 HOUR), DATE_SUB(NOW(), INTERVAL 12 HOUR)
FROM sys_user u
JOIN train t ON t.train_no = 'G7011'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 2 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'BUSINESS_CLASS'
WHERE u.username = 'alice';

-- 11 bob：D3125 一等座，已支付
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, created_at, updated_at)
SELECT 'TTSEED00000011', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'PAID', 'ALIPAY',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 6 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 6 DAY),
       DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'D3125'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 6 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'FIRST_CLASS'
WHERE u.username = 'bob';

-- 12 charlie：T109 硬卧，已退票（手续费 5%）
INSERT INTO ticket_order (order_no, user_id, schedule_id, inventory_id, seat_type, unit_price, quantity, total_amount, contact_phone, status, payment_method, pay_deadline, pay_time, refund_time, refund_amount, refund_fee, created_at, updated_at)
SELECT 'TTSEED00000012', u.id, s.id, i.id, i.seat_type, i.price, 1, i.price, u.phone, 'REFUNDED', 'ALIPAY',
       DATE_ADD(DATE_SUB(NOW(), INTERVAL 7 DAY), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 7 DAY),
       DATE_SUB(NOW(), INTERVAL 2 DAY), i.price - ROUND(i.price * 0.05, 2), ROUND(i.price * 0.05, 2),
       DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM sys_user u
JOIN train t ON t.train_no = 'T109'
JOIN train_schedule s ON s.train_id = t.id AND DATE(s.depart_datetime) = DATE_ADD(CURDATE(), INTERVAL 4 DAY)
JOIN ticket_inventory i ON i.schedule_id = s.id AND i.seat_type = 'HARD_SLEEPER'
WHERE u.username = 'charlie';

-- ------------------------------------------------------------
-- 8. 示例订单乘车人
-- ------------------------------------------------------------
INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '张小明', '330102199005061234', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000001';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '张小明', '330102199005061234', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000002';
INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '李思琪', '330102199203124567', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000002';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '李思琪', '330102199203124567', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000003';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '李思琪', '330102199203124567', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000004';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '王浩然', '440305199811203456', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000005';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '王浩然', '440305199811203456', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000006';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '陈雨桐', '420106199507182345', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000007';
INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '陈雨泽', '420106200001012345', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000007';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '陈雨桐', '420106199507182345', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000008';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '张小明', '330102199005061234', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000009';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '李思琪', '330102199203124567', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000010';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '王浩然', '440305199811203456', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000011';

INSERT INTO order_passenger (order_id, passenger_name, id_card, created_at)
SELECT o.id, '陈雨桐', '420106199507182345', o.created_at FROM ticket_order o WHERE o.order_no = 'TTSEED00000012';

-- ------------------------------------------------------------
-- 9. 退票记录
-- ------------------------------------------------------------
INSERT INTO refund_record (refund_no, order_id, user_id, refund_amount, fee_amount, reason, status, created_at)
SELECT 'RFSEED00000001', o.id, o.user_id, o.refund_amount, o.refund_fee, '行程变更', 'SUCCESS', o.refund_time
FROM ticket_order o WHERE o.order_no = 'TTSEED00000004';

INSERT INTO refund_record (refund_no, order_id, user_id, refund_amount, fee_amount, reason, status, created_at)
SELECT 'RFSEED00000002', o.id, o.user_id, o.refund_amount, o.refund_fee, '行程变更', 'SUCCESS', o.refund_time
FROM ticket_order o WHERE o.order_no = 'TTSEED00000009';

INSERT INTO refund_record (refund_no, order_id, user_id, refund_amount, fee_amount, reason, status, created_at)
SELECT 'RFSEED00000003', o.id, o.user_id, o.refund_amount, o.refund_fee, '行程变更', 'SUCCESS', o.refund_time
FROM ticket_order o WHERE o.order_no = 'TTSEED00000012';

-- ------------------------------------------------------------
-- 10. 根据有效订单（待支付、已支付）占用库存，校准可用库存
-- ------------------------------------------------------------
UPDATE ticket_inventory i
LEFT JOIN (
    SELECT inventory_id, SUM(quantity) AS reserved
    FROM ticket_order
    WHERE status IN ('PENDING_PAYMENT', 'PAID')
    GROUP BY inventory_id
) r ON r.inventory_id = i.id
SET i.available_stock = i.total_stock - COALESCE(r.reserved, 0);
