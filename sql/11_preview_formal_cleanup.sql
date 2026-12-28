-- V1.9.6 正式数据清理预检（只读，不含个人联系方式、密码哈希、附件路径）
SET NAMES utf8mb4;
USE agri_traceability;

-- 已由用户确认的16个测试批次；实际执行脚本另有ID+编号严格核验。
SELECT t.id, t.batch_no, t.status, t.product_id, t.base_id, t.owner_id,
       (SELECT COUNT(*) FROM trace_attachment a WHERE a.batch_id=t.id) AS attachments,
       (SELECT COUNT(*) FROM completeness_result r WHERE r.batch_id=t.id) AS scores,
       (SELECT COUNT(*) FROM published_logistics_event l WHERE l.batch_id=t.id) AS logistics,
       (SELECT COUNT(*) FROM batch_audit ba WHERE ba.batch_id=t.id) AS audits
FROM trace_batch t WHERE t.id BETWEEN 1 AND 16 ORDER BY t.id;

-- 核对所有基地，明确用户手工创建的测试基地ID。
SELECT b.id,b.base_name,b.owner_id,b.status,
       CASE WHEN b.base_name IN ('【演示】青岚草莓试验基地','【演示】锦溪柑橘示范园','【演示】沐阳果品试验园','【演示】湖畔茶果示范基地')
            AND LEFT(u.username,10)='demo_seed_' THEN '固定初始化项'
            WHEN b.base_name REGEXP '演示|测试|样例|模拟' OR b.description REGEXP '演示|测试|样例|模拟' THEN '待人工确认'
            ELSE '默认保留' END AS cleanup_hint,
       (SELECT COUNT(*) FROM trace_batch t WHERE t.base_id=b.id AND t.id BETWEEN 1 AND 16) AS confirmed_batch_count,
       (SELECT COUNT(*) FROM trace_batch t WHERE t.base_id=b.id AND t.id NOT BETWEEN 1 AND 16) AS other_batches,
       (SELECT COUNT(*) FROM origin_profile o WHERE o.base_id=b.id) AS origin_profiles
FROM planting_base b LEFT JOIN sys_user u ON u.id=b.owner_id ORDER BY b.id;

SELECT p.id,p.product_name,p.owner_id,p.category_id,p.status,
       CASE WHEN p.product_name IN ('【演示】高架草莓','【演示】晚熟柑橘','【演示】脆甜苹果','【演示】高丛蓝莓','【演示】绿茶鲜叶')
            AND LEFT(u.username,10)='demo_seed_' THEN '固定初始化项'
            WHEN p.product_name REGEXP '演示|测试|样例|模拟' OR p.description REGEXP '演示|测试|样例|模拟' THEN '待人工确认'
            ELSE '默认保留' END AS cleanup_hint,
       (SELECT COUNT(*) FROM trace_batch t WHERE t.product_id=p.id AND t.id BETWEEN 1 AND 16) AS confirmed_batch_count,
       (SELECT COUNT(*) FROM trace_batch t WHERE t.product_id=p.id AND t.id NOT BETWEEN 1 AND 16) AS other_batches,
       (SELECT COUNT(*) FROM origin_profile o WHERE o.product_id=p.id) AS origin_profiles
FROM agri_product p JOIN sys_user u ON u.id=p.owner_id ORDER BY p.id;

SELECT n.id,n.title,n.status,n.created_by,
       CASE WHEN n.title IN ('【演示】田野档案平台试运行说明','【演示】农户入驻申请流程示例','【演示】数据维护通知','【演示】公告草稿示例','【演示】已撤回公告示例','【演示】已过期公告示例')
            AND u.username='demo_seed_admin' THEN '固定初始化项'
            WHEN n.title REGEXP '演示|测试|样例|模拟' OR n.content LIKE '%【演示】%' THEN '待人工确认'
            ELSE '默认保留' END AS cleanup_hint
FROM sys_notice n JOIN sys_user u ON u.id=n.created_by ORDER BY n.id;

-- 仅显示内部账号ID、角色、状态及种子标识，不输出普通账号名称。
SELECT u.id,u.role_code,u.status,
       CASE WHEN u.username IN ('demo_seed_admin','demo_seed_farmer_sc','demo_seed_farmer_sd','demo_seed_farmer_zj','demo_seed_farmer_pending','demo_seed_farmer_rejected') THEN '固定初始化账号'
            WHEN u.username='test_farmer_01' THEN '历史测试登录账号（可选保留）'
            ELSE '默认保留' END AS account_kind,
       (SELECT COUNT(*) FROM planting_base b WHERE b.owner_id=u.id) AS bases,
       (SELECT COUNT(*) FROM agri_product p WHERE p.owner_id=u.id) AS products,
       (SELECT COUNT(*) FROM trace_batch t WHERE t.owner_id=u.id) AS batches,
       (SELECT COUNT(*) FROM farmer_application a WHERE a.applicant_id=u.id OR a.reviewer_id=u.id) AS applications
FROM sys_user u ORDER BY u.id;

SELECT a.id,a.applicant_id,a.review_status,
       CASE WHEN a.proof_type='DEMO_PLACEHOLDER' AND a.proof_file_path LIKE 'DEMO_ONLY/NO_REAL_FILE/%'
                 AND u.username IN ('demo_seed_farmer_sc','demo_seed_farmer_sd','demo_seed_farmer_zj','demo_seed_farmer_pending','demo_seed_farmer_rejected')
            THEN '固定初始化申请' ELSE '默认保留' END AS cleanup_hint
FROM farmer_application a JOIN sys_user u ON u.id=a.applicant_id ORDER BY a.id;

SELECT o.id,o.base_id,o.product_id,
       CASE WHEN o.feature_tags LIKE '%DEMO%' OR o.information_source LIKE '%DEMO%' OR o.information_source LIKE '%【演示】%' THEN '样例候选' ELSE '默认保留' END AS cleanup_hint
FROM origin_profile o ORDER BY o.id;

SELECT COUNT(*) AS formal_category_count FROM product_category;
SELECT COUNT(*) AS enabled_rule_count FROM completeness_rule WHERE enabled=1;
SELECT COUNT(*) AS non_seed_enabled_admin_count FROM sys_user
WHERE role_code='ADMIN' AND status=1 AND username<>'demo_seed_admin';
