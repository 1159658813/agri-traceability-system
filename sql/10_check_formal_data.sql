-- V1.9.5 正式数据核查；只读查询，任何非零结果均须人工核对。
-- 候选条件仅用于发现历史标记，不等价于证明是真实/虚构数据；不自动清理。
SET NAMES utf8mb4;
USE agri_traceability;

SELECT '分类' AS item, COUNT(*) AS candidate_count FROM product_category WHERE category_name LIKE '%【演示】%'
UNION ALL SELECT '账号', COUNT(*) FROM sys_user WHERE LEFT(username,10) = 'demo_seed_' OR username = 'test_farmer_01' OR display_name LIKE '%演示%'
UNION ALL SELECT '入驻申请', COUNT(*) FROM farmer_application WHERE proof_type = 'DEMO_PLACEHOLDER' OR proof_file_path LIKE 'DEMO_ONLY/NO_REAL_FILE/%' OR application_note LIKE '%【演示】%' OR review_comment LIKE '%【演示】%'
UNION ALL SELECT '种植基地', COUNT(*) FROM planting_base WHERE base_name REGEXP '演示|测试|样例|模拟' OR description REGEXP '演示|测试|样例|模拟' OR address LIKE '%演示地址%'
UNION ALL SELECT '产品', COUNT(*) FROM agri_product WHERE product_name REGEXP '演示|测试|样例|模拟' OR description REGEXP '演示|测试|样例|模拟'
UNION ALL SELECT '溯源批次', COUNT(*) FROM trace_batch WHERE batch_no LIKE 'DEMO-%' OR trace_code LIKE 'DEMO-%' OR remark LIKE '%【演示】%'
UNION ALL SELECT '农事记录', COUNT(*) FROM farm_record WHERE operation_type LIKE '%【演示】%' OR description LIKE '%【演示】%'
UNION ALL SELECT '采收记录', COUNT(*) FROM harvest_record WHERE grade LIKE '%【演示】%' OR remark LIKE '%【演示】%'
UNION ALL SELECT '质检记录', COUNT(*) FROM quality_inspection WHERE inspection_item LIKE '%【演示】%' OR inspection_org LIKE '%【演示】%' OR report_no LIKE 'DEMO-%' OR remark LIKE '%【演示】%'
UNION ALL SELECT '流通记录', COUNT(*) FROM circulation_record WHERE remark LIKE '%【演示】%'
UNION ALL SELECT '发布后物流', COUNT(*) FROM published_logistics_event WHERE remark LIKE '%【演示】%'
UNION ALL SELECT '审核记录', COUNT(*) FROM batch_audit WHERE comment LIKE '%【演示%' OR comment LIKE '%【样例批次】%'
UNION ALL SELECT '平台公告', COUNT(*) FROM sys_notice WHERE title REGEXP '演示|测试|样例|模拟' OR content LIKE '%【演示】%'
UNION ALL SELECT '产地特色', COUNT(*) FROM origin_profile WHERE feature_tags LIKE '%DEMO%' OR information_source LIKE '%DEMO%' OR information_source LIKE '%【演示】%';

-- 复核候选批次及依赖数量：包括现有代码中的样例判定和历史测试账号。
-- 只展示编号、状态及计数，不输出联系方式、私人文件路径、报告正文。
SELECT t.id, t.batch_no, t.status,
       (SELECT COUNT(*) FROM trace_attachment a WHERE a.batch_id=t.id) AS attachments,
       (SELECT COUNT(*) FROM completeness_result r WHERE r.batch_id=t.id) AS scoring_history,
       (SELECT COUNT(*) FROM published_logistics_event l WHERE l.batch_id=t.id) AS logistics_events,
       (SELECT COUNT(*) FROM batch_audit ba WHERE ba.batch_id=t.id) AS audit_history
FROM trace_batch t
JOIN agri_product p ON p.id=t.product_id
JOIN planting_base b ON b.id=t.base_id
JOIN sys_user u ON u.id=t.owner_id
WHERE t.batch_no LIKE 'DEMO-%' OR t.trace_code LIKE 'DEMO-%'
   OR p.product_name REGEXP '演示|测试|样例|模拟' OR b.base_name REGEXP '演示|测试|样例|模拟'
   OR t.remark LIKE '%【演示】%'
   OR LEFT(u.username,10) = 'demo_seed_' OR u.username='test_farmer_01'
   OR EXISTS (SELECT 1 FROM quality_inspection q WHERE q.batch_id=t.id
       AND (q.remark LIKE '%【演示】%' OR q.inspection_item LIKE '%【演示】%'))
   OR EXISTS (SELECT 1 FROM batch_audit ba WHERE ba.batch_id=t.id
       AND (ba.comment LIKE '【演示测试】%' OR ba.comment LIKE '【演示】%' OR ba.comment LIKE '【样例批次】%'))
ORDER BY t.id;

-- 解除模拟内容不等于证明真实生产；保留备份，按实际数据来源人工确认。
