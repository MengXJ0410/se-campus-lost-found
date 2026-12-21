-- ============================================================
-- 量寻失物招领 · 校园失物招领系统 模拟业务数据脚本（MySQL 8.0）
-- 依赖 schema.sql；发帖/认领时间相对执行时刻生成，便于看板展示近 7 天趋势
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
-- 4. 失物/招领信息
-- ------------------------------------------------------------
INSERT INTO item_post (id, post_type, title, description, category_id, location_id, place_detail, event_time, publisher_id, cover_image, status, audit_remark, view_count, created_at, updated_at) VALUES
(1, 'FOUND', '捡到一把黑色雨伞，伞柄有校徽挂件',
 '今天上午在图书馆三楼东侧自习区捡到一把黑色长柄雨伞，伞柄上挂着一个蓝色校徽挂件，伞面收拢处有一小段白色绑带。请失主描述挂件细节后提交认领申请。',
 5, 1, '图书馆三楼东侧自习区', DATE_SUB(NOW(), INTERVAL 2 HOUR), 2, NULL, 'PUBLISHED', NULL, 36, DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(2, 'LOST', '丢失学生卡一张，姓名王浩然',
 '昨天傍晚在第一食堂二楼窗口附近丢失学生卡一张，卡面姓名王浩然，学号尾号 0417，卡套为透明磨砂款。如有人拾到请联系我，非常感谢！',
 1, 4, '第一食堂二楼窗口附近', DATE_SUB(NOW(), INTERVAL 1 DAY), 4, NULL, 'PUBLISHED', NULL, 52, DATE_SUB(NOW(), INTERVAL 22 HOUR), DATE_SUB(NOW(), INTERVAL 22 HOUR)),
(3, 'FOUND', '捡到白色 AirPods 耳机盒（含右耳）',
 '今天下午在体育馆羽毛球馆入口处的休息凳上捡到白色 AirPods 耳机盒，盒内只有右耳耳机，充电盒背面有一道浅浅的划痕。已交到体育馆前台值班室代管，也可在此提交认领申请。',
 2, 8, '体育馆羽毛球馆入口', DATE_SUB(NOW(), INTERVAL 3 HOUR), 5, NULL, 'PUBLISHED', NULL, 28, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(4, 'LOST', '丢失蓝色保温杯，贴有小熊贴纸',
 '今天中午在第一教学楼 305 教室上课时落下蓝色保温杯一个，杯身贴着一只棕色小熊贴纸，杯盖为白色，杯底有一圈轻微掉漆。可能被同学误拿或交到教学楼值班室。',
 5, 2, '第一教学楼 305 教室', DATE_SUB(NOW(), INTERVAL 5 HOUR), 2, NULL, 'PUBLISHED', NULL, 41, DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(5, 'FOUND', '捡到《线性代数》课本，内有笔记',
 '昨天下午在第二教学楼 108 教室最后一排捡到《线性代数》教材一本，封面写有“信息工程学院”字样，书内夹着一张写满公式的便签和几页课堂笔记。',
 3, 3, '第二教学楼 108 教室', DATE_SUB(NOW(), INTERVAL 1 DAY), 3, NULL, 'PUBLISHED', NULL, 19, DATE_SUB(NOW(), INTERVAL 20 HOUR), DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(6, 'LOST', '丢失一串钥匙，有蓝色门禁卡套',
 '两天前晚上在东区 3 号宿舍楼门口丢失一串钥匙，共三把，挂着一个蓝色门禁卡套和一只小黄鸭挂件，其中一把是自行车钥匙。若有好心同学拾到，请提交认领或联系我。',
 4, 6, '东区 3 号宿舍楼门口', DATE_SUB(NOW(), INTERVAL 2 DAY), 4, NULL, 'PUBLISHED', NULL, 44, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(7, 'FOUND', '捡到黑色无线鼠标一个',
 '四天前在图书馆四楼电子阅览室 27 号机位捡到黑色无线鼠标一个，鼠标底部贴着一小块绿色标签，接收器收纳在电池仓内。一直放在阅览室管理台，请失主尽快认领。',
 2, 1, '图书馆四楼电子阅览室', DATE_SUB(NOW(), INTERVAL 4 DAY), 2, NULL, 'PUBLISHED', NULL, 23, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(8, 'LOST', '丢失粉色棒球帽，帽檐有字母刺绣',
 '三天前傍晚在操场东侧看台看球时落下粉色棒球帽一顶，帽檐上有白色字母刺绣，帽子内侧写有我的名字缩写。当晚回去找时已经不见了。',
 6, 9, '操场东侧看台', DATE_SUB(NOW(), INTERVAL 3 DAY), 3, NULL, 'PUBLISHED', NULL, 17, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(9, 'FOUND', '捡到学生证，姓名李思琪',
 '今天中午在第二食堂一楼收餐处捡到学生证一本，姓名李思琪，学院为信息工程学院。学生证暂时由第二食堂一楼服务台保管，请本人携带身份证件前往领取，也可先提交认领申请。',
 1, 5, '第二食堂一楼收餐处', DATE_SUB(NOW(), INTERVAL 6 HOUR), 2, NULL, 'PUBLISHED', NULL, 31, DATE_SUB(NOW(), INTERVAL 6 HOUR), DATE_SUB(NOW(), INTERVAL 6 HOUR)),
(10, 'LOST', '丢失黑色双肩包，内有考研资料',
 '两天前中午在第一教学楼一楼大厅丢失黑色双肩包一个，包内有考研英语真题、笔记本和一把折叠伞，包侧网兜放着一瓶矿泉水。目前已有同学联系并提供线索，正在交接中。',
 7, 2, '第一教学楼一楼大厅', DATE_SUB(NOW(), INTERVAL 2 DAY), 5, NULL, 'RESERVED', NULL, 63, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(11, 'LOST', '丢失银色 U 盘 64G，挂有红色挂绳',
 '六天前在图书馆二楼借阅台办理借书时丢失银色 U 盘一个，容量 64G，U 盘上挂着红色挂绳，里面存有课程设计资料，对我非常重要。目前已顺利找回，感谢拾到的同学！',
 2, 1, '图书馆二楼借阅台', DATE_SUB(NOW(), INTERVAL 6 DAY), 2, NULL, 'COMPLETED', NULL, 48, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(12, 'FOUND', '捡到一串钥匙（三把，含自行车钥匙）',
 '五天前在体育馆更衣室门口捡到钥匙一串，共三把，其中一把是自行车钥匙，钥匙扣为透明圆形款。已与失主核对信息并完成交接。',
 4, 8, '体育馆更衣室门口', DATE_SUB(NOW(), INTERVAL 5 DAY), 3, NULL, 'COMPLETED', NULL, 39, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 30 HOUR)),
(13, 'LOST', '丢失黑色钱包，内有少量现金和校园卡',
 '今天中午在第一食堂一楼靠窗餐桌遗失黑色短款钱包一个，内有少量现金、校园卡和一张银行卡，钱包内侧有姓名缩写。拾到者请联系我，必有感谢。',
 7, 4, '第一食堂一楼靠窗餐桌', DATE_SUB(NOW(), INTERVAL 1 HOUR), 2, NULL, 'PENDING_REVIEW', NULL, 0, DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 30 MINUTE)),
(14, 'FOUND', '捡到一个物品',
 '捡到一个物品，失主速联系。',
 7, 7, '西区宿舍附近', DATE_SUB(NOW(), INTERVAL 3 DAY), 4, NULL, 'REJECTED', '信息描述过于简略，请补充物品特征、拾获时间与具体地点后重新提交', 4, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(15, 'LOST', '丢失一张旧校园公交卡',
 '四天前在校园快递驿站取件时丢失旧校园公交卡一张，卡面贴有透明保护膜。已在驿站附近找过但没有找到，如有人看到请告知，谢谢。',
 1, 10, '校园快递驿站取件区', DATE_SUB(NOW(), INTERVAL 4 DAY), 4, NULL, 'OFF_SHELF', NULL, 6, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(16, 'FOUND', '捡到一只白色充电宝，带 Type-C 数据线',
 '今天上午在第一食堂一楼充电插座旁捡到白色充电宝一个，容量 10000mAh，侧面贴有一张蓝色卡通贴纸，旁边还连着一根白色 Type-C 数据线。请失主描述贴纸图案后认领。',
 2, 4, '第一食堂一楼充电插座旁', DATE_SUB(NOW(), INTERVAL 4 HOUR), 5, NULL, 'PUBLISHED', NULL, 15, DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(17, 'FOUND', '实验室619倒数第三排捡到小米充电宝',
 '在实验室619倒数第三排座位捡到一只白色小米充电宝，机身正面印有 xiaomi 标识，自带一根灰色短数据线，外壳有轻微使用痕迹。已原样保持在拾获位置附近，请失主描述充电宝容量与外观细节后提交认领申请。',
 2, 11, '实验室619倒数第三排', DATE_SUB(NOW(), INTERVAL 1 HOUR), 2, '/uploads/images/seed-xiaomi-powerbank-619.jpg', 'PUBLISHED', NULL, 21, DATE_SUB(NOW(), INTERVAL 55 MINUTE), DATE_SUB(NOW(), INTERVAL 55 MINUTE)),
(18, 'FOUND', '教室621窗台上捡到 OPPO 蓝牙耳机',
 '在教室621窗台上捡到白色 OPPO 蓝牙耳机充电盒一只，盒盖正面印有 oppo 标识，底部可见充电接口与指示灯孔。耳机盒暂由拾获者妥善保管，请失主说明耳机型号、丢失时间及盒身特征后提交认领申请。',
 2, 12, '教室621窗台', DATE_SUB(NOW(), INTERVAL 30 MINUTE), 2, '/uploads/images/seed-oppo-earbuds-621.jpg', 'PUBLISHED', NULL, 18, DATE_SUB(NOW(), INTERVAL 25 MINUTE), DATE_SUB(NOW(), INTERVAL 25 MINUTE));

-- 信息图片：仅预置用户提供的两张真实失物实拍图，其余信息封面与图片均留空，由发布者自行上传真实图片
INSERT INTO item_image (id, post_id, image_url, sort_order, created_at) VALUES
(1, 17, '/uploads/images/seed-xiaomi-powerbank-619.jpg', 0, DATE_SUB(NOW(), INTERVAL 55 MINUTE)),
(2, 18, '/uploads/images/seed-oppo-earbuds-621.jpg', 0, DATE_SUB(NOW(), INTERVAL 25 MINUTE));

-- ------------------------------------------------------------
-- 5. 认领申请（覆盖待审核、已通过、待交接/已完成、驳回、撤销）
-- ------------------------------------------------------------
INSERT INTO claim_application (id, claim_no, post_id, claimant_id, publisher_id, proof_description, contact_phone, status, review_remark, reviewed_at, cancelled_at, handover_time, handover_remark, created_at, updated_at) VALUES
(1, 'CLMSEED00000001', 1, 4, 2, '黑色长柄雨伞，伞柄上是蓝色校徽挂件，伞面收拢处有白色绑带。今天上午十点左右在图书馆三楼东侧自习区丢失，可能是离开时落在座位旁。', '13734567890', 'PENDING', NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_SUB(NOW(), INTERVAL 30 MINUTE)),
(2, 'CLMSEED00000002', 10, 4, 5, '黑色双肩包，侧面网兜里有一把折叠伞，包内考研英语真题的扉页写着我的名字王浩然，另有一本蓝色封面的笔记本。', '13734567890', 'APPROVED', '信息核对一致，请今天下午到第一教学楼大厅交接。', DATE_SUB(NOW(), INTERVAL 20 HOUR), NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(3, 'CLMSEED00000003', 11, 3, 2, '银色 U 盘 64G，挂有红色挂绳，U 盘外壳靠近接口处有一个小缺口，里面是我课程设计的资料文件夹。', '13923456789', 'COMPLETED', '信息核对无误，可以交接。', DATE_SUB(NOW(), INTERVAL 42 HOUR), NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), '已当面交接并确认物品无误。', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 'CLMSEED00000004', 12, 4, 3, '钥匙一串共三把，其中一把是自行车钥匙，钥匙扣是透明圆形款，上面印有一只小猫图案。', '13734567890', 'COMPLETED', '描述与拾获物品一致。', DATE_SUB(NOW(), INTERVAL 44 HOUR), NULL, DATE_SUB(NOW(), INTERVAL 30 HOUR), '已在体育馆门口完成交接，感谢拾到的同学。', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 30 HOUR)),
(5, 'CLMSEED00000005', 4, 3, 2, '蓝色保温杯，杯盖是白色的，杯身有卡通贴纸，杯底有一点掉漆。今天中午在第一教学楼上课时弄丢了。', '13923456789', 'REJECTED', '描述的特征与发布信息不完全一致，请补充保温杯底部贴纸图案后重新申请。', DATE_SUB(NOW(), INTERVAL 3 HOUR), NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 4 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(6, 'CLMSEED00000006', 7, 5, 2, '黑色无线鼠标，底部有一小块绿色标签，接收器在电池仓里。四天前在图书馆四楼电子阅览室使用过电脑。', '13645678901', 'CANCELLED', '申请人已撤销申请。', NULL, DATE_SUB(NOW(), INTERVAL 60 HOUR), NULL, NULL, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 60 HOUR)),
(7, 'CLMSEED00000007', 3, 2, 5, '白色 AirPods 耳机盒，背面有一道浅划痕，盒内只有右耳耳机。今天下午在体育馆羽毛球馆入口休息时遗失，左耳耳机还在我这里。', '13812345678', 'PENDING', NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR));

-- ------------------------------------------------------------
-- 6. 站内通知
-- ------------------------------------------------------------
INSERT INTO notification (id, user_id, type, title, content, related_type, related_id, is_read, created_at) VALUES
(1, 2, 'CLAIM_SUBMITTED', '收到新的认领申请', '王浩然 对《捡到一把黑色雨伞，伞柄有校徽挂件》提交了认领申请，请及时审核。', 'CLAIM', 1, 0, DATE_SUB(NOW(), INTERVAL 30 MINUTE)),
(2, 2, 'CLAIM_CANCELLED', '认领申请已撤销', '陈雨桐 撤销了对《捡到黑色无线鼠标一个》的认领申请。', 'CLAIM', 6, 1, DATE_SUB(NOW(), INTERVAL 60 HOUR)),
(3, 2, 'CLAIM_SUBMITTED', '收到新的认领申请', '李思琪 对《丢失银色 U 盘 64G，挂有红色挂绳》提交了认领申请。', 'CLAIM', 3, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 5, 'CLAIM_SUBMITTED', '收到新的认领申请', '王浩然 对《丢失黑色双肩包，内有考研资料》提交了认领申请，请及时审核。', 'CLAIM', 2, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 4, 'CLAIM_APPROVED', '认领申请已通过', '你针对《丢失黑色双肩包，内有考研资料》的认领申请已通过审核，请尽快与发布者联系交接。', 'CLAIM', 2, 0, DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(6, 3, 'HANDOVER_COMPLETED', '物品交接已完成', '你针对《丢失银色 U 盘 64G，挂有红色挂绳》的认领已确认归还，感谢使用量寻失物招领。', 'CLAIM', 3, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(7, 3, 'CLAIM_REJECTED', '认领申请未通过', '很遗憾，你对《丢失蓝色保温杯，贴有小熊贴纸》的认领申请未通过：描述的特征与发布信息不完全一致，请补充保温杯底部贴纸图案后重新申请。', 'CLAIM', 5, 0, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(8, 5, 'CLAIM_SUBMITTED', '收到新的认领申请', '孟鑫杰 对《捡到白色 AirPods 耳机盒（含右耳）》提交了认领申请，请及时审核。', 'CLAIM', 7, 0, DATE_SUB(NOW(), INTERVAL 1 HOUR));
