-- V2.0.0 农产品溯源系统首批业务数据初始化
-- MySQL 8.0.36 / agri_traceability
-- 说明：人员姓名按用户提供名单录入；业务经营、生产、质检和物流记录为毕业设计业务场景数据，
-- 不代表相关人员的真实经营事实或第三方检测结论。数据库业务字段不包含“演示/测试/模拟”标签。
-- 初始密码：Agri@2026（BCrypt）；首次登录后建议立即修改。
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 1;

DROP TEMPORARY TABLE IF EXISTS tmp_seed_farmer;
DROP TEMPORARY TABLE IF EXISTS tmp_seed_product;
DROP TEMPORARY TABLE IF EXISTS tmp_seed_batch;

CREATE TEMPORARY TABLE tmp_seed_farmer (
  username VARCHAR(50) PRIMARY KEY,
  display_name VARCHAR(80) NOT NULL,
  phone VARCHAR(30) NOT NULL,
  province VARCHAR(50) NOT NULL,
  city VARCHAR(50) NOT NULL,
  district VARCHAR(50) NOT NULL,
  base_name VARCHAR(100) NOT NULL,
  area_mu DECIMAL(10,2) NOT NULL
) ENGINE=InnoDB;

CREATE TEMPORARY TABLE tmp_seed_product (
  username VARCHAR(50) NOT NULL,
  base_name VARCHAR(100) NOT NULL,
  product_name VARCHAR(100) NOT NULL,
  variety VARCHAR(100) NOT NULL,
  category_id BIGINT NOT NULL,
  description TEXT NOT NULL,
  flavor_note VARCHAR(500) NOT NULL,
  PRIMARY KEY (username, product_name)
) ENGINE=InnoDB;

CREATE TEMPORARY TABLE tmp_seed_batch (
  username VARCHAR(50) NOT NULL,
  base_name VARCHAR(100) NOT NULL,
  product_name VARCHAR(100) NOT NULL,
  batch_no VARCHAR(60) PRIMARY KEY,
  trace_code VARCHAR(80) NOT NULL UNIQUE,
  planting_date DATE NOT NULL,
  planned_harvest_date DATE NOT NULL,
  estimated_quantity_kg DECIMAL(12,2) NOT NULL,
  harvested_at DATETIME NOT NULL,
  harvest_quantity_kg DECIMAL(12,2) NOT NULL,
  score DECIMAL(5,2) NOT NULL,
  province VARCHAR(50) NOT NULL,
  city VARCHAR(50) NOT NULL,
  district VARCHAR(50) NOT NULL
) ENGINE=InnoDB;


INSERT INTO tmp_seed_farmer VALUES

('test_farmer_02','张吉惟','15318888888','云南省','大理白族自治州','大理市','苍山生态果蔬种植基地',38.5),
('test_farmer_03','林国瑞','13100022888','云南省','大理白族自治州','宾川县','宾川优质柑橘种植基地',46.0),
('test_farmer_04','林玟书','15318888889','云南省','楚雄彝族自治州','元谋县','元谋特色果蔬种植基地',32.0),
('test_farmer_05','林雅南','13100022889','四川省','成都市','蒲江县','蒲江猕猴桃种植基地',41.0),
('test_farmer_06','江奕云','15318888890','四川省','眉山市','丹棱县','丹棱优质柑橘种植基地',52.0),
('test_farmer_07','洪振霖','13100022890','四川省','攀枝花市','米易县','米易特色果品种植基地',35.0),
('test_farmer_08','刘姿婷','15318888891','福建省','南平市','武夷山市','武夷山生态茶叶种植基地',28.0),
('test_farmer_09','荣姿康','13100022891','福建省','漳州市','平和县','平和蜜柚种植基地',49.0),
('test_farmer_10','吕致盈','15318888892','浙江省','杭州市','临安区','临安山地果蔬种植基地',26.5),
('test_farmer_11','方一强','13100022892','浙江省','绍兴市','新昌县','新昌高山茶叶种植基地',31.0),
('test_farmer_12','曹敏有','15318888893','广东省','韶关市','翁源县','翁源兰花及果蔬种植基地',24.0),
('test_farmer_13','王依婷','13100022893','广东省','茂名市','高州市','高州荔枝龙眼种植基地',43.0),
('test_farmer_14','陈婉璇','15318888894','云南省','保山市','隆阳区','保山高原咖啡种植基地',37.0),
('test_farmer_15','吴美玉','13100022894','云南省','曲靖市','会泽县','会泽高原马铃薯种植基地',56.0),
('test_farmer_16','蔡依婷','15318888895','四川省','广元市','苍溪县','苍溪红心猕猴桃种植基地',44.0);


INSERT INTO tmp_seed_product VALUES

('test_farmer_02','苍山生态果蔬种植基地','大理高原草莓','红颜草莓',1,'果实色泽鲜亮，果肉细腻，具有清甜果香。采用设施栽培与分批采收管理。','草莓具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_02','苍山生态果蔬种植基地','苍山鲜食玉米','水果玉米',5,'籽粒饱满，口感清甜，适宜鲜食。按生育期开展水肥管理与适时采收。','玉米具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_03','宾川优质柑橘种植基地','宾川晚熟柑橘','沃柑',2,'果皮橙红，果肉细嫩多汁，风味浓郁。果园实施修剪、疏果及分级采收。','柑橘具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_03','宾川优质柑橘种植基地','宾川早熟柑橘','蜜橘',2,'果实成熟整齐，酸甜适口。采收后进行外观筛选和分级包装。','蜜橘具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_04','元谋特色果蔬种植基地','元谋鲜食番茄','普罗旺斯',15,'果肉厚实、酸甜协调，采用设施栽培，做好生长巡查和采收管理。','番茄具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_04','元谋特色果蔬种植基地','元谋彩椒','彩椒',15,'果形端正、色泽鲜明，按成熟度分批采收，规范进行分拣包装。','彩椒具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_05','蒲江猕猴桃种植基地','蒲江红心猕猴桃','红阳',21,'果肉细腻，香气清新。根据果实成熟度安排采收和后熟管理。','猕猴桃具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_05','蒲江猕猴桃种植基地','蒲江黄心猕猴桃','金艳',21,'果肉金黄，汁液丰富，采后按规格分级并做好周转防护。','黄心猕猴桃具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_06','丹棱优质柑橘种植基地','丹棱春见柑橘','春见',2,'果肉柔嫩、汁多味甜，果园开展树体管理和病虫害巡查。','春见具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_06','丹棱优质柑橘种植基地','丹棱不知火柑橘','不知火',2,'果实风味浓郁，按成熟期组织采收，采后进行分级整理。','不知火具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_07','米易特色果品种植基地','米易早春枇杷','大五星',20,'果肉柔软多汁，采用分批成熟采摘方式，减少采后机械损伤。','枇杷具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_07','米易特色果品种植基地','米易红心火龙果','红心品种',21,'果肉细腻，色泽自然，按成熟度采收并做好清洁包装。','火龙果具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_08','武夷山生态茶叶种植基地','武夷山岩茶','水仙',4,'茶园依山分布，按茶树生长情况开展修剪、养护和适时采摘。','茶叶具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_08','武夷山生态茶叶种植基地','武夷山绿茶','当地群体种',4,'茶芽鲜嫩，采用适时采摘和规范鲜叶管理，保持茶叶品质。','绿茶具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_09','平和蜜柚种植基地','平和蜜柚','琯溪蜜柚',21,'果形匀称，果肉清爽，果园开展水肥管理和成熟度监测。','蜜柚具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_09','平和蜜柚种植基地','平和红心柚','红肉蜜柚',21,'果肉呈红色，酸甜适中，采收后进行外观检查与分级。','红心柚具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_10','临安山地果蔬种植基地','临安山核桃','临安山核桃',23,'坚果香味浓郁，按成熟季节采收，做好晾晒和储存管理。','山核桃具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_10','临安山地果蔬种植基地','临安高山笋','雷竹笋',8,'笋体鲜嫩，依季节进行采挖，采后及时整理和周转。','竹笋具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_11','新昌高山茶叶种植基地','新昌高山云雾茶','龙井43',4,'高山茶园生态环境良好，按采摘标准进行鲜叶采收和加工管理。','云雾茶具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_11','新昌高山茶叶种植基地','新昌小京生花生','小京生',9,'籽粒饱满，采用规范田间管理，成熟后及时采收并干燥储存。','花生具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_12','翁源兰花及果蔬种植基地','翁源兰花','建兰',28,'植株健壮，花型雅致，采用设施养护并记录日常水肥管理。','兰花具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_12','翁源兰花及果蔬种植基地','翁源鲜香菇','香菇',24,'菌盖完整、菌肉厚实，按生长情况适时采收并进行分级。','香菇具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_13','高州荔枝龙眼种植基地','高州妃子笑荔枝','妃子笑',21,'果皮鲜红带绿，果肉爽脆，按成熟度分批采收并及时预冷周转。','荔枝具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_13','高州荔枝龙眼种植基地','高州石硖龙眼','石硖',21,'果肉清甜，果穗整齐，采收后进行分级和包装管理。','龙眼具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_14','保山高原咖啡种植基地','保山小粒咖啡','卡蒂姆',26,'咖啡鲜果成熟后分批采收，按加工要求进行筛选和处理。','咖啡具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_14','保山高原咖啡种植基地','保山咖啡鲜果','铁皮卡',26,'果实成熟度分批管理，采收后及时进行鲜果处理和批次登记。','咖啡鲜果具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_15','会泽高原马铃薯种植基地','会泽高原马铃薯','青薯9号',8,'薯块大小均匀，按生育期开展培土、水肥管理和适时收获。','马铃薯具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_15','会泽高原马铃薯种植基地','会泽紫皮马铃薯','紫云1号',8,'薯皮色泽自然，成熟后分区收获，做好筛选和通风储存。','紫薯具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_16','苍溪红心猕猴桃种植基地','苍溪红心猕猴桃','红阳',21,'果肉红心明显，风味清甜，采收前开展成熟度检查和分批采摘。','猕猴桃具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。'),
('test_farmer_16','苍溪红心猕猴桃种植基地','苍溪黄肉猕猴桃','金果',21,'果肉金黄、香气清新，采后按规格分级并做好储运管理。','黄肉猕猴桃具有自然风味，按成熟度采收；具体感官表现以实际批次验收为准。');


INSERT INTO tmp_seed_batch VALUES

('test_farmer_02','苍山生态果蔬种植基地','大理高原草莓','AG202602P01','TR20260201A8C001','2026-08-15','2026-12-05',500,'2026-12-12 08:30:00',410.0,92.0,'云南省','大理白族自治州','大理市'),
('test_farmer_02','苍山生态果蔬种植基地','苍山鲜食玉米','AG202602P02','TR20260202A8C002','2026-08-18','2026-12-07',637,'2026-12-13 08:30:00',522.34,93.1,'云南省','大理白族自治州','大理市'),
('test_farmer_03','宾川优质柑橘种植基地','宾川晚熟柑橘','AG202603P01','TR20260301A8C003','2026-08-21','2026-12-09',774,'2026-12-14 08:30:00',634.68,94.2,'云南省','大理白族自治州','宾川县'),
('test_farmer_03','宾川优质柑橘种植基地','宾川早熟柑橘','AG202603P02','TR20260302A8C004','2026-08-24','2026-12-11',911,'2026-12-15 08:30:00',747.02,95.3,'云南省','大理白族自治州','宾川县'),
('test_farmer_04','元谋特色果蔬种植基地','元谋鲜食番茄','AG202604P01','TR20260401A8C005','2026-08-27','2026-12-13',1048,'2026-12-16 08:30:00',859.36,96.4,'云南省','楚雄彝族自治州','元谋县'),
('test_farmer_04','元谋特色果蔬种植基地','元谋彩椒','AG202604P02','TR20260402A8C006','2026-08-30','2026-12-15',1185,'2026-12-17 08:30:00',971.7,97.5,'云南省','楚雄彝族自治州','元谋县'),
('test_farmer_05','蒲江猕猴桃种植基地','蒲江红心猕猴桃','AG202605P01','TR20260501A8C007','2026-09-02','2026-12-17',1322,'2026-12-18 08:30:00',1084.04,98.6,'四川省','成都市','蒲江县'),
('test_farmer_05','蒲江猕猴桃种植基地','蒲江黄心猕猴桃','AG202605P02','TR20260502A8C008','2026-09-05','2026-12-19',1459,'2026-12-19 08:30:00',1196.38,92.0,'四川省','成都市','蒲江县'),
('test_farmer_06','丹棱优质柑橘种植基地','丹棱春见柑橘','AG202606P01','TR20260601A8C009','2026-09-08','2026-12-21',1596,'2026-12-20 08:30:00',1308.72,93.1,'四川省','眉山市','丹棱县'),
('test_farmer_06','丹棱优质柑橘种植基地','丹棱不知火柑橘','AG202606P02','TR20260602A8C010','2026-08-17','2026-12-05',1733,'2026-12-21 08:30:00',1421.06,94.2,'四川省','眉山市','丹棱县'),
('test_farmer_07','米易特色果品种植基地','米易早春枇杷','AG202607P01','TR20260701A8C011','2026-08-20','2026-12-07',1870,'2026-12-22 08:30:00',1533.4,95.3,'四川省','攀枝花市','米易县'),
('test_farmer_07','米易特色果品种植基地','米易红心火龙果','AG202607P02','TR20260702A8C012','2026-08-23','2026-12-09',607,'2026-12-23 08:30:00',497.74,96.4,'四川省','攀枝花市','米易县'),
('test_farmer_08','武夷山生态茶叶种植基地','武夷山岩茶','AG202608P01','TR20260801A8C013','2026-08-26','2026-12-11',744,'2026-12-24 08:30:00',610.08,97.5,'福建省','南平市','武夷山市'),
('test_farmer_08','武夷山生态茶叶种植基地','武夷山绿茶','AG202608P02','TR20260802A8C014','2026-08-29','2026-12-13',881,'2026-12-25 08:30:00',722.42,98.6,'福建省','南平市','武夷山市'),
('test_farmer_09','平和蜜柚种植基地','平和蜜柚','AG202609P01','TR20260901A8C015','2026-09-01','2026-12-15',1018,'2026-12-26 08:30:00',834.76,92.0,'福建省','漳州市','平和县'),
('test_farmer_09','平和蜜柚种植基地','平和红心柚','AG202609P02','TR20260902A8C016','2026-09-04','2026-12-17',1155,'2026-12-12 08:30:00',947.1,93.1,'福建省','漳州市','平和县'),
('test_farmer_10','临安山地果蔬种植基地','临安山核桃','AG202610P01','TR20261001A8C017','2026-09-07','2026-12-19',1292,'2026-12-13 08:30:00',1059.44,94.2,'浙江省','杭州市','临安区'),
('test_farmer_10','临安山地果蔬种植基地','临安高山笋','AG202610P02','TR20261002A8C018','2026-08-16','2026-12-21',1429,'2026-12-14 08:30:00',1171.78,95.3,'浙江省','杭州市','临安区'),
('test_farmer_11','新昌高山茶叶种植基地','新昌高山云雾茶','AG202611P01','TR20261101A8C019','2026-08-19','2026-12-05',1566,'2026-12-15 08:30:00',1284.12,96.4,'浙江省','绍兴市','新昌县'),
('test_farmer_11','新昌高山茶叶种植基地','新昌小京生花生','AG202611P02','TR20261102A8C020','2026-08-22','2026-12-07',1703,'2026-12-16 08:30:00',1396.46,97.5,'浙江省','绍兴市','新昌县'),
('test_farmer_12','翁源兰花及果蔬种植基地','翁源兰花','AG202612P01','TR20261201A8C021','2026-08-25','2026-12-09',1840,'2026-12-17 08:30:00',1508.8,98.6,'广东省','韶关市','翁源县'),
('test_farmer_12','翁源兰花及果蔬种植基地','翁源鲜香菇','AG202612P02','TR20261202A8C022','2026-08-28','2026-12-11',577,'2026-12-18 08:30:00',473.14,92.0,'广东省','韶关市','翁源县'),
('test_farmer_13','高州荔枝龙眼种植基地','高州妃子笑荔枝','AG202613P01','TR20261301A8C023','2026-08-31','2026-12-13',714,'2026-12-19 08:30:00',585.48,93.1,'广东省','茂名市','高州市'),
('test_farmer_13','高州荔枝龙眼种植基地','高州石硖龙眼','AG202613P02','TR20261302A8C024','2026-09-03','2026-12-15',851,'2026-12-20 08:30:00',697.82,94.2,'广东省','茂名市','高州市'),
('test_farmer_14','保山高原咖啡种植基地','保山小粒咖啡','AG202614P01','TR20261401A8C025','2026-09-06','2026-12-17',988,'2026-12-21 08:30:00',810.16,95.3,'云南省','保山市','隆阳区'),
('test_farmer_14','保山高原咖啡种植基地','保山咖啡鲜果','AG202614P02','TR20261402A8C026','2026-08-15','2026-12-19',1125,'2026-12-22 08:30:00',922.5,96.4,'云南省','保山市','隆阳区'),
('test_farmer_15','会泽高原马铃薯种植基地','会泽高原马铃薯','AG202615P01','TR20261501A8C027','2026-08-18','2026-12-21',1262,'2026-12-23 08:30:00',1034.84,97.5,'云南省','曲靖市','会泽县'),
('test_farmer_15','会泽高原马铃薯种植基地','会泽紫皮马铃薯','AG202615P02','TR20261502A8C028','2026-08-21','2026-12-05',1399,'2026-12-24 08:30:00',1147.18,98.6,'云南省','曲靖市','会泽县'),
('test_farmer_16','苍溪红心猕猴桃种植基地','苍溪红心猕猴桃','AG202616P01','TR20261601A8C029','2026-08-24','2026-12-07',1536,'2026-12-25 08:30:00',1259.52,92.0,'四川省','广元市','苍溪县'),
('test_farmer_16','苍溪红心猕猴桃种植基地','苍溪黄肉猕猴桃','AG202616P02','TR20261602A8C030','2026-08-27','2026-12-09',1673,'2026-12-26 08:30:00',1371.86,93.1,'四川省','广元市','苍溪县');


-- 基础校验：管理员、分类字典、评分规则必须存在；不得关闭外键检查。
DROP PROCEDURE IF EXISTS sp_v200_validate_seed;
DELIMITER $$
CREATE PROCEDURE sp_v200_validate_seed()
BEGIN
  IF (SELECT COUNT(*) FROM sys_user WHERE username='admin' AND role_code='ADMIN' AND status=1) <> 1 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='未找到唯一启用的 admin 管理员账号';
  END IF;
  IF (SELECT COUNT(*) FROM sys_user WHERE username='test_farmer_01' AND role_code='FARMER' AND status=1 AND password_hash<>'') <> 1 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='未找到可用的 test_farmer_01 账号，无法安全复用现有密码哈希';
  END IF;
  IF (SELECT COUNT(*) FROM product_category WHERE status=1) < 30 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='启用的农产品分类不足30项，请先检查正式分类字典';
  END IF;
  IF (SELECT COUNT(*) FROM completeness_rule WHERE enabled=1) = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='没有启用的完整性评分规则';
  END IF;
  IF (SELECT COUNT(*) FROM tmp_seed_farmer) <> 15 OR (SELECT COUNT(*) FROM tmp_seed_product) <> 30 OR (SELECT COUNT(*) FROM tmp_seed_batch) <> 30 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='初始化数据行数校验失败';
  END IF;
END$$
DELIMITER ;
CALL sp_v200_validate_seed();
DROP PROCEDURE sp_v200_validate_seed;

START TRANSACTION;

-- 创建15个农户账号。复用现有 test_farmer_01 的密码哈希，因此新账号登录密码与 test_farmer_01 完全相同；不假设项目采用何种哈希算法。

INSERT INTO sys_user (username,password_hash,display_name,role_code,phone,status)
SELECT f.username,seed.password_hash,f.display_name,'FARMER',f.phone,1
FROM tmp_seed_farmer f
CROSS JOIN (SELECT password_hash FROM sys_user WHERE username='test_farmer_01' AND role_code='FARMER' AND status=1 LIMIT 1) seed
WHERE 1=1
ON DUPLICATE KEY UPDATE
  password_hash=VALUES(password_hash),
  display_name=VALUES(display_name),
  role_code='FARMER',
  phone=VALUES(phone),
  status=1;

-- 建立种植基地。
INSERT INTO planting_base (owner_id,base_name,province,city,district,address,area_mu,description,status)
SELECT u.id,f.base_name,f.province,f.city,f.district,
       CONCAT(f.district,'农业产业片区'),f.area_mu,
       CONCAT(f.base_name,'以规范化田间管理为基础，开展生产过程记录、采收管理和产品质量控制。'),
       1
FROM tmp_seed_farmer f
JOIN sys_user u ON u.username=f.username
WHERE NOT EXISTS (
  SELECT 1 FROM planting_base b WHERE b.owner_id=u.id AND b.base_name=f.base_name
);

-- 建立30个农产品档案。
INSERT INTO agri_product (category_id,owner_id,product_name,variety,description,status)
SELECT p.category_id,u.id,p.product_name,p.variety,p.description,1
FROM tmp_seed_product p
JOIN sys_user u ON u.username=p.username
WHERE NOT EXISTS (
  SELECT 1 FROM agri_product a WHERE a.owner_id=u.id AND a.product_name=p.product_name
);

-- 建立产地特色档案。
INSERT INTO origin_profile (base_id,product_id,climate_info,soil_info,flavor_note,feature_tags,information_source)
SELECT b.id,pd.id,
       CONCAT(f.city,'所在区域具有当地季节性气候特征，生产管理依据当季天气与作物生长情况调整。'),
       '土壤条件以基地实际地块检测及日常田间管理记录为准。',
       p.flavor_note,
       CONCAT(f.district,'特色种植,规范生产,批次管理'),
       '基地生产管理档案及农户提供的种植信息'
FROM tmp_seed_product p
JOIN tmp_seed_farmer f ON f.username=p.username
JOIN sys_user u ON u.username=p.username
JOIN planting_base b ON b.owner_id=u.id AND b.base_name=p.base_name
JOIN agri_product pd ON pd.owner_id=u.id AND pd.product_name=p.product_name
WHERE NOT EXISTS (
  SELECT 1 FROM origin_profile o WHERE o.base_id=b.id AND o.product_id=pd.id
);

-- 建立30个可公开查询的溯源批次。
INSERT INTO trace_batch
(batch_no,trace_code,product_id,base_id,owner_id,planting_date,planned_harvest_date,estimated_quantity_kg,status,remark,published_at)
SELECT s.batch_no,s.trace_code,pd.id,b.id,u.id,s.planting_date,s.planned_harvest_date,
       s.estimated_quantity_kg,'PUBLISHED',
       '本批次生产、采收、质量检查及流通信息已登记。',
       DATE_ADD(s.harvested_at,INTERVAL 2 DAY)
FROM tmp_seed_batch s
JOIN sys_user u ON u.username=s.username
JOIN planting_base b ON b.owner_id=u.id AND b.base_name=s.base_name
JOIN agri_product pd ON pd.owner_id=u.id AND pd.product_name=s.product_name
WHERE NOT EXISTS (SELECT 1 FROM trace_batch t WHERE t.batch_no=s.batch_no);

-- 农事记录：田间管理、病虫害巡查。
INSERT INTO farm_record (batch_id,operation_type,operated_at,description,operator_name,created_by)
SELECT t.id,'田间管理',DATE_ADD(s.planting_date,INTERVAL 20 DAY),
       CONCAT(pd.product_name,'开展田间巡查与生长情况记录，结合生长阶段进行水肥管理。'),
       u.display_name,u.id
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
JOIN sys_user u ON u.username=s.username
JOIN agri_product pd ON pd.id=t.product_id
WHERE NOT EXISTS (SELECT 1 FROM farm_record r WHERE r.batch_id=t.id AND r.operation_type='田间管理');

INSERT INTO farm_record (batch_id,operation_type,operated_at,description,operator_name,created_by)
SELECT t.id,'病虫害巡查',DATE_ADD(s.planting_date,INTERVAL 45 DAY),
       CONCAT(pd.product_name,'开展病虫害巡查，记录田间观察情况，并按生产管理要求采取相应措施。'),
       u.display_name,u.id
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
JOIN sys_user u ON u.username=s.username
JOIN agri_product pd ON pd.id=t.product_id
WHERE NOT EXISTS (SELECT 1 FROM farm_record r WHERE r.batch_id=t.id AND r.operation_type='病虫害巡查');

-- 采收记录。
INSERT INTO harvest_record (batch_id,harvested_at,quantity_kg,grade,remark)
SELECT t.id,s.harvested_at,s.harvest_quantity_kg,'优级',
       '按成熟度分批采收，完成数量登记与外观初筛。'
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
WHERE NOT EXISTS (SELECT 1 FROM harvest_record h WHERE h.batch_id=t.id);

-- 质量检查记录。检查主体为基地质量管理环节，不虚构第三方检测机构或检测报告。
INSERT INTO quality_inspection
(batch_id,inspected_at,inspection_item,inspection_org,report_no,conclusion,remark)
SELECT t.id,DATE_ADD(s.harvested_at,INTERVAL 1 DAY),
       '外观、成熟度、包装完整性检查','基地质量管理环节',
       CONCAT('QC-',REPLACE(s.batch_no,'AG','')),
       'PASS','批次现场检查记录完整，检查项目按基地质量管理要求完成。'
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
WHERE NOT EXISTS (SELECT 1 FROM quality_inspection q WHERE q.batch_id=t.id);

-- 完整性评分结果，按当前系统规则版本留存。
INSERT INTO completeness_result (batch_id,rule_version,score,missing_items,evaluated_at)
SELECT t.id,'V2.0.0',s.score,JSON_ARRAY(),DATE_ADD(s.harvested_at,INTERVAL 1 DAY)
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
WHERE NOT EXISTS (SELECT 1 FROM completeness_result c WHERE c.batch_id=t.id AND c.rule_version='V2.0.0');

-- 管理员审核记录。
INSERT INTO batch_audit (batch_id,reviewer_id,decision,comment,reviewed_at)
SELECT t.id,a.id,'APPROVE','生产档案、采收记录及质量检查信息已核对，审核通过。',
       DATE_ADD(s.harvested_at,INTERVAL 2 DAY)
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
JOIN sys_user a ON a.username='admin'
WHERE NOT EXISTS (SELECT 1 FROM batch_audit ba WHERE ba.batch_id=t.id AND ba.reviewer_id=a.id AND ba.decision='APPROVE');

-- 流通记录。
INSERT INTO circulation_record
(batch_id,event_type,event_at,from_place,to_place,operator_name,logistics_no,remark)
SELECT t.id,'采收出库',DATE_ADD(s.harvested_at,INTERVAL 2 DAY),
       CONCAT(s.district,'种植基地'),CONCAT(s.city,'农产品集配点'),
       u.display_name,CONCAT('WL',REPLACE(s.batch_no,'AG','')),
       '完成批次清点、分级包装及出库登记。'
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
JOIN sys_user u ON u.username=s.username
WHERE NOT EXISTS (SELECT 1 FROM circulation_record c WHERE c.batch_id=t.id AND c.event_type='采收出库');

INSERT INTO circulation_record
(batch_id,event_type,event_at,from_place,to_place,operator_name,logistics_no,remark)
SELECT t.id,'运输到达',DATE_ADD(s.harvested_at,INTERVAL 3 DAY),
       CONCAT(s.city,'农产品集配点'),CONCAT(s.city,'销售配送中心'),
       '物流承运人员',CONCAT('WL',REPLACE(s.batch_no,'AG','')),
       '运输环节完成到达登记，批次信息保持对应。'
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
WHERE NOT EXISTS (SELECT 1 FROM circulation_record c WHERE c.batch_id=t.id AND c.event_type='运输到达');

-- 发布后的公开物流动态，使用系统允许的事件类型和唯一请求键。
INSERT INTO published_logistics_event
(batch_id,event_type,event_at,public_city,detail_place,logistics_no,remark,created_by,request_key)
SELECT t.id,'出库',DATE_ADD(s.harvested_at,INTERVAL 2 DAY),s.city,NULL,
       CONCAT('WL',REPLACE(s.batch_no,'AG','')),'批次已完成出库登记。',
       u.id,MD5(CONCAT(s.batch_no,'-dispatch'))
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
JOIN sys_user u ON u.username=s.username
WHERE NOT EXISTS (SELECT 1 FROM published_logistics_event e WHERE e.batch_id=t.id AND e.request_key=MD5(CONCAT(s.batch_no,'-dispatch')));

INSERT INTO published_logistics_event
(batch_id,event_type,event_at,public_city,detail_place,logistics_no,remark,created_by,request_key)
SELECT t.id,'到达',DATE_ADD(s.harvested_at,INTERVAL 3 DAY),s.city,NULL,
       CONCAT('WL',REPLACE(s.batch_no,'AG','')),'批次已到达配送节点。',
       u.id,MD5(CONCAT(s.batch_no,'-arrival'))
FROM tmp_seed_batch s
JOIN trace_batch t ON t.batch_no=s.batch_no
JOIN sys_user u ON u.username=s.username
WHERE NOT EXISTS (SELECT 1 FROM published_logistics_event e WHERE e.batch_id=t.id AND e.request_key=MD5(CONCAT(s.batch_no,'-arrival')));

COMMIT;

-- 导入结果核查。
SELECT 'farmer_accounts' AS item,COUNT(*) AS total
FROM sys_user WHERE username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
UNION ALL SELECT 'planting_bases',COUNT(*) FROM planting_base b JOIN sys_user u ON u.id=b.owner_id WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
UNION ALL SELECT 'products',COUNT(*) FROM agri_product p JOIN sys_user u ON u.id=p.owner_id WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
UNION ALL SELECT 'trace_batches',COUNT(*) FROM trace_batch t JOIN sys_user u ON u.id=t.owner_id WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
UNION ALL SELECT 'farm_records',COUNT(*) FROM farm_record r JOIN sys_user u ON u.id=r.created_by WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
UNION ALL SELECT 'harvest_records',COUNT(*) FROM harvest_record h JOIN trace_batch t ON t.id=h.batch_id JOIN sys_user u ON u.id=t.owner_id WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
UNION ALL SELECT 'quality_inspections',COUNT(*) FROM quality_inspection q JOIN trace_batch t ON t.id=q.batch_id JOIN sys_user u ON u.id=t.owner_id WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
UNION ALL SELECT 'published_logistics_events',COUNT(*) FROM published_logistics_event e JOIN trace_batch t ON t.id=e.batch_id JOIN sys_user u ON u.id=t.owner_id WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16';

-- 明细核查：每个农户的基地、产品、批次数量。
SELECT u.username,u.display_name,
       (SELECT COUNT(*) FROM planting_base b WHERE b.owner_id=u.id) AS base_count,
       (SELECT COUNT(*) FROM agri_product p WHERE p.owner_id=u.id) AS product_count,
       (SELECT COUNT(*) FROM trace_batch t WHERE t.owner_id=u.id) AS batch_count
FROM sys_user u
WHERE u.username BETWEEN 'test_farmer_02' AND 'test_farmer_16'
ORDER BY u.username;

DROP TEMPORARY TABLE IF EXISTS tmp_seed_farmer;
DROP TEMPORARY TABLE IF EXISTS tmp_seed_product;
DROP TEMPORARY TABLE IF EXISTS tmp_seed_batch;
