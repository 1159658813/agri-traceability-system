-- V1.9.6：清理全部已确认测试业务数据；保留正式 admin 与 test_farmer_01 两个账号。
-- 危险操作：务必备份完整数据库及私有文件目录，停止前后端，先执行11并人工核对。
-- 不在代码中关闭外键，不删除实体文件，不修改正式分类、评分规则或真实管理员账号。
SET NAMES utf8mb4;
USE agri_traceability;

-- 必须先完成完整数据库及附件目录备份，并核对11号预检结果，再设置确认值。
SET @tyd_confirm_cleanup = 'CONFIRM_C129D84_16_BATCHES';
-- 根据用户确认的预检截图：删除无归属测试基地、test_farmer_01名下测试基地/产品及测试公告。
SET @tyd_extra_base_ids = '[1,6,7]';
SET @tyd_extra_product_ids = '[6,7]';
SET @tyd_extra_notice_ids = '[7]';
-- 保留 test_farmer_01 登录账号，仅删除其测试业务档案及入驻申请。
SET @tyd_remove_test_farmer = 0;

DELIMITER $$
DROP PROCEDURE IF EXISTS cleanup_tyd_confirmed_v196$$
CREATE PROCEDURE cleanup_tyd_confirmed_v196()
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    IF COALESCE(@tyd_confirm_cleanup,'') <> 'CONFIRM_C129D84_16_BATCHES' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='未确认备份及清理范围，未删除任何数据';
    END IF;
    IF @@SESSION.foreign_key_checks <> 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='外键检查未启用，停止清理';
    END IF;
    IF (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE()
        AND TABLE_NAME IN ('trace_attachment','published_logistics_event','completeness_result','batch_audit','circulation_record','quality_inspection','harvest_record','farm_record','trace_batch','origin_profile','farmer_application','sys_notice','agri_product','planting_base','sys_user')
        AND ENGINE='InnoDB') <> 15 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='业务表缺失或非事务引擎，停止清理';
    END IF;
    IF @tyd_remove_test_farmer IS NULL OR @tyd_remove_test_farmer NOT IN (0,1)
        OR JSON_VALID(@tyd_extra_base_ids) <> 1 OR JSON_VALID(@tyd_extra_product_ids) <> 1 OR JSON_VALID(@tyd_extra_notice_ids) <> 1
        OR JSON_TYPE(CAST(@tyd_extra_base_ids AS JSON)) <> 'ARRAY'
        OR JSON_TYPE(CAST(@tyd_extra_product_ids AS JSON)) <> 'ARRAY'
        OR JSON_TYPE(CAST(@tyd_extra_notice_ids AS JSON)) <> 'ARRAY' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='确认参数无效，未删除任何数据';
    END IF;

    DROP TEMPORARY TABLE IF EXISTS tmp_tyd_batch, tmp_tyd_base, tmp_tyd_product, tmp_tyd_notice, tmp_tyd_user;
    CREATE TEMPORARY TABLE tmp_tyd_batch (id BIGINT PRIMARY KEY, batch_no VARCHAR(60) NOT NULL UNIQUE) ENGINE=InnoDB;
    CREATE TEMPORARY TABLE tmp_tyd_base (id BIGINT PRIMARY KEY) ENGINE=InnoDB;
    CREATE TEMPORARY TABLE tmp_tyd_product (id BIGINT PRIMARY KEY) ENGINE=InnoDB;
    CREATE TEMPORARY TABLE tmp_tyd_notice (id BIGINT PRIMARY KEY) ENGINE=InnoDB;
    CREATE TEMPORARY TABLE tmp_tyd_user (id BIGINT PRIMARY KEY) ENGINE=InnoDB;

    START TRANSACTION;

    INSERT INTO tmp_tyd_batch VALUES
        (1,'DEMO-TYD-001'),(2,'DEMO-TYD-002'),(3,'DEMO-TYD-003'),(4,'DEMO-TYD-004'),
        (5,'DEMO-TYD-005'),(6,'DEMO-TYD-006'),(7,'DEMO-TYD-007'),(8,'DEMO-TYD-008'),
        (9,'DEMO-TYD-009'),(10,'DEMO-TYD-010'),(11,'DEMO-TYD-011'),
        (12,'BT20261028A9477CC4597E'),(13,'BT20261028119AEF375474'),
        (14,'BT2026122686B0847E29D4'),(15,'BT20261226492CAD9A0368'),(16,'BT2026122872ACFDAFA916');

    -- 严格验证用户截图中的ID与编号，非此数据库或数据变化时中止。
    IF (SELECT COUNT(*) FROM trace_batch t JOIN tmp_tyd_batch s ON t.id=s.id AND BINARY t.batch_no=BINARY s.batch_no) <> 16 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='16个确认批次的ID与编号不完全匹配，停止清理并重新核对';
    END IF;

    -- 固定种子档案：同时匹配原始名称与种子归属，分类字典完全不参与删除。
    INSERT INTO tmp_tyd_base
    SELECT b.id FROM planting_base b JOIN sys_user u ON u.id=b.owner_id
    WHERE (b.base_name IN ('【演示】青岚草莓试验基地','【演示】锦溪柑橘示范园') AND u.username='demo_seed_farmer_sc')
       OR (b.base_name='【演示】沐阳果品试验园' AND u.username='demo_seed_farmer_sd')
       OR (b.base_name='【演示】湖畔茶果示范基地' AND u.username='demo_seed_farmer_zj');

    INSERT INTO tmp_tyd_product
    SELECT p.id FROM agri_product p JOIN sys_user u ON u.id=p.owner_id
    WHERE (p.product_name IN ('【演示】高架草莓','【演示】晚熟柑橘') AND u.username='demo_seed_farmer_sc')
       OR (p.product_name IN ('【演示】脆甜苹果','【演示】高丛蓝莓') AND u.username='demo_seed_farmer_sd')
       OR (p.product_name='【演示】绿茶鲜叶' AND u.username='demo_seed_farmer_zj');

    INSERT INTO tmp_tyd_notice
    SELECT n.id FROM sys_notice n JOIN sys_user u ON u.id=n.created_by
    WHERE u.username='demo_seed_admin' AND n.title IN ('【演示】田野档案平台试运行说明','【演示】农户入驻申请流程示例','【演示】数据维护通知','【演示】公告草稿示例','【演示】已撤回公告示例','【演示】已过期公告示例');

    -- 额外ID须实际存在且存在测试特征、与已确认测试批次关联，或属于已确认的 test_farmer_01 测试档案。
    IF EXISTS (SELECT 1 FROM JSON_TABLE(@tyd_extra_base_ids,'$[*]' COLUMNS(id BIGINT PATH '$' ERROR ON EMPTY ERROR ON ERROR)) j
        LEFT JOIN planting_base b ON b.id=j.id
        WHERE b.id IS NULL OR NOT (COALESCE(b.base_name,'') REGEXP '演示|测试|样例|模拟'
            OR COALESCE(b.description,'') REGEXP '演示|测试|样例|模拟'
            OR EXISTS (SELECT 1 FROM trace_batch t JOIN tmp_tyd_batch s ON t.id=s.id WHERE t.base_id=b.id))) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='额外基地ID不存在或没有测试关联，停止清理';
    END IF;
    IF EXISTS (SELECT 1 FROM JSON_TABLE(@tyd_extra_product_ids,'$[*]' COLUMNS(id BIGINT PATH '$' ERROR ON EMPTY ERROR ON ERROR)) j
        LEFT JOIN agri_product p ON p.id=j.id
        WHERE p.id IS NULL OR NOT (COALESCE(p.product_name,'') REGEXP '演示|测试|样例|模拟'
            OR COALESCE(p.description,'') REGEXP '演示|测试|样例|模拟'
            OR EXISTS (SELECT 1 FROM trace_batch t JOIN tmp_tyd_batch s ON t.id=s.id WHERE t.product_id=p.id)
            OR EXISTS (SELECT 1 FROM sys_user u WHERE u.id=p.owner_id AND u.username='test_farmer_01'))) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='额外产品ID不存在或没有测试关联，停止清理';
    END IF;
    IF EXISTS (SELECT 1 FROM JSON_TABLE(@tyd_extra_notice_ids,'$[*]' COLUMNS(id BIGINT PATH '$' ERROR ON EMPTY ERROR ON ERROR)) j
        LEFT JOIN sys_notice n ON n.id=j.id
        WHERE n.id IS NULL OR NOT (COALESCE(n.title,'') REGEXP '演示|测试|样例|模拟' OR COALESCE(n.content,'') LIKE '%【演示】%')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='额外公告ID不存在或没有测试标记，停止清理';
    END IF;

    INSERT INTO tmp_tyd_base SELECT DISTINCT id FROM JSON_TABLE(@tyd_extra_base_ids,'$[*]' COLUMNS(id BIGINT PATH '$')) j WHERE j.id IS NOT NULL
        ON DUPLICATE KEY UPDATE id=tmp_tyd_base.id;
    INSERT INTO tmp_tyd_product SELECT DISTINCT id FROM JSON_TABLE(@tyd_extra_product_ids,'$[*]' COLUMNS(id BIGINT PATH '$')) j WHERE j.id IS NOT NULL
        ON DUPLICATE KEY UPDATE id=tmp_tyd_product.id;
    INSERT INTO tmp_tyd_notice SELECT DISTINCT id FROM JSON_TABLE(@tyd_extra_notice_ids,'$[*]' COLUMNS(id BIGINT PATH '$')) j WHERE j.id IS NOT NULL
        ON DUPLICATE KEY UPDATE id=tmp_tyd_notice.id;

    INSERT INTO tmp_tyd_user
    SELECT id FROM sys_user
    WHERE (username='demo_seed_admin' AND role_code='ADMIN')
       OR (username IN ('demo_seed_farmer_sc','demo_seed_farmer_sd','demo_seed_farmer_zj','demo_seed_farmer_pending','demo_seed_farmer_rejected') AND role_code='FARMER')
       OR (@tyd_remove_test_farmer=1 AND username='test_farmer_01' AND role_code='FARMER');

    IF NOT EXISTS (SELECT 1 FROM sys_user u LEFT JOIN tmp_tyd_user s ON s.id=u.id
        WHERE u.role_code='ADMIN' AND u.status=1 AND s.id IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='清理后将没有其他启用管理员，停止清理';
    END IF;

    -- 不允许删除仍被保留批次引用的基地或产品。
    IF EXISTS (SELECT 1 FROM trace_batch t JOIN tmp_tyd_base b ON b.id=t.base_id LEFT JOIN tmp_tyd_batch s ON s.id=t.id WHERE s.id IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='候选基地被其他批次引用，停止清理';
    END IF;
    IF EXISTS (SELECT 1 FROM trace_batch t JOIN tmp_tyd_product p ON p.id=t.product_id LEFT JOIN tmp_tyd_batch s ON s.id=t.id WHERE s.id IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='候选产品被其他批次引用，停止清理';
    END IF;

    -- 先删批次子表（包含后续版本新增评分快照、附件元数据和物流），再删批次。
    DELETE a FROM trace_attachment a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM published_logistics_event a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM completeness_result a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM batch_audit a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM circulation_record a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM quality_inspection a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM harvest_record a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM farm_record a JOIN tmp_tyd_batch s ON s.id=a.batch_id;
    DELETE a FROM trace_batch a JOIN tmp_tyd_batch s ON s.id=a.id;

    -- 仅清理双方均在已确认删除清单且带样例标记的产地特色；其他引用由外键阻止整笔事务。
    DELETE o FROM origin_profile o
    JOIN tmp_tyd_base b ON b.id=o.base_id
    JOIN tmp_tyd_product p ON p.id=o.product_id;

    -- 删除 test_farmer_01 的测试入驻申请，但保留该账号本身以供后续验收登录。
    DELETE a FROM farmer_application a
    JOIN sys_user u ON u.id=a.applicant_id
    WHERE u.username='test_farmer_01';

    -- 仅固定种子占位申请，不删除其他真实证明材料记录。
    DELETE a FROM farmer_application a JOIN sys_user u ON u.id=a.applicant_id JOIN tmp_tyd_user s ON s.id=u.id
    WHERE u.username IN ('demo_seed_farmer_sc','demo_seed_farmer_sd','demo_seed_farmer_zj','demo_seed_farmer_pending','demo_seed_farmer_rejected')
      AND a.proof_type='DEMO_PLACEHOLDER' AND a.proof_file_path LIKE 'DEMO_ONLY/NO_REAL_FILE/%'
      AND a.application_note='【演示】测试申请，仅用于 V1.3 审核界面联调。';

    DELETE n FROM sys_notice n JOIN tmp_tyd_notice s ON s.id=n.id;
    DELETE p FROM agri_product p JOIN tmp_tyd_product s ON s.id=p.id;
    DELETE b FROM planting_base b JOIN tmp_tyd_base s ON s.id=b.id;
    -- 若账号还有任何保留的真实/未确认记录引用，MySQL外键会拒绝，事务全部回滚。
    DELETE u FROM sys_user u JOIN tmp_tyd_user s ON s.id=u.id;

    COMMIT;
    SELECT '已提交清理事务' AS result,
           (SELECT COUNT(*) FROM tmp_tyd_batch) AS removed_batches,
           (SELECT COUNT(*) FROM tmp_tyd_base) AS selected_bases,
           (SELECT COUNT(*) FROM tmp_tyd_product) AS selected_products,
           (SELECT COUNT(*) FROM tmp_tyd_notice) AS selected_notices,
           (SELECT COUNT(*) FROM tmp_tyd_user) AS selected_accounts;

    DROP TEMPORARY TABLE IF EXISTS tmp_tyd_batch, tmp_tyd_base, tmp_tyd_product, tmp_tyd_notice, tmp_tyd_user;
END$$
DELIMITER ;

CALL cleanup_tyd_confirmed_v196();
DROP PROCEDURE IF EXISTS cleanup_tyd_confirmed_v196;

-- 数据库事务不删除物理文件。附件实体文件必须先离线备份，再按核查结果人工处理；不可上传到Git。
-- 保留正式 admin 与 test_farmer_01 两个账号；正式分类及完整性规则不在删除范围内。
-- 成功执行后不要重复运行本脚本。
