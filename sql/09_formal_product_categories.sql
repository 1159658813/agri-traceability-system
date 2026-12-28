-- V1.9.5 正式分类字典：适用已存在的 MySQL 8.0.36 数据库。
-- 先备份；请停止前后端写入。事务内仅变更 product_category；
-- 不改分类ID、已有状态、已有排序、产品关联、批次或任何私人文件。
-- 若两种同名分类并存，整笔回滚并报错，先由管理员核对，不自动合并或删除。
SET NAMES utf8mb4;
USE agri_traceability;

DELIMITER $$
DROP PROCEDURE IF EXISTS migrate_tyd_formal_categories_v195$$
CREATE PROCEDURE migrate_tyd_formal_categories_v195()
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    START TRANSACTION;

    IF EXISTS (
        SELECT 1 FROM product_category old_category
        JOIN product_category formal_category
          ON formal_category.category_name = SUBSTRING(old_category.category_name, 5)
        WHERE old_category.category_name IN ('【演示】浆果类','【演示】柑橘类','【演示】仁果类','【演示】茶叶类')
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '分类重名冲突，请先核对分类ID及关联产品';
    END IF;

    UPDATE product_category
       SET category_name = SUBSTRING(category_name, 5)
     WHERE category_name IN ('【演示】浆果类','【演示】柑橘类','【演示】仁果类','【演示】茶叶类');

    INSERT INTO product_category (category_name, sort_order, status)
    SELECT catalog.category_name, catalog.sort_order, 1
    FROM (
        SELECT '浆果类' AS category_name, 10 AS sort_order
        UNION ALL SELECT '柑橘类', 20
        UNION ALL SELECT '仁果类', 30
        UNION ALL SELECT '茶叶类', 40
        UNION ALL SELECT '谷物类', 50
        UNION ALL SELECT '杂粮类', 60
        UNION ALL SELECT '豆类', 70
        UNION ALL SELECT '薯芋类', 80
        UNION ALL SELECT '油料类', 90
        UNION ALL SELECT '糖料类', 100
        UNION ALL SELECT '叶菜类', 110
        UNION ALL SELECT '根菜类', 120
        UNION ALL SELECT '茎菜类', 130
        UNION ALL SELECT '花菜类', 140
        UNION ALL SELECT '茄果类', 150
        UNION ALL SELECT '瓜菜类', 160
        UNION ALL SELECT '鲜豆荚类', 170
        UNION ALL SELECT '葱蒜类', 180
        UNION ALL SELECT '水生蔬菜类', 190
        UNION ALL SELECT '核果类', 200
        UNION ALL SELECT '热带及亚热带水果类', 210
        UNION ALL SELECT '瓜果类', 220
        UNION ALL SELECT '坚果类', 230
        UNION ALL SELECT '食用菌类', 240
        UNION ALL SELECT '香辛料类', 250
        UNION ALL SELECT '咖啡及可可类', 260
        UNION ALL SELECT '药用植物类', 270
        UNION ALL SELECT '食用花卉类', 280
        UNION ALL SELECT '纤维作物类', 290
        UNION ALL SELECT '其他种植农产品', 300
    ) catalog
    WHERE NOT EXISTS (
        SELECT 1 FROM product_category existing_category
        WHERE existing_category.category_name = catalog.category_name
    );

    COMMIT;
END$$
DELIMITER ;

CALL migrate_tyd_formal_categories_v195();
DROP PROCEDURE IF EXISTS migrate_tyd_formal_categories_v195;

-- 验证：保留已有行和原ID，补足30个建议分类；已有停用分类不会自动启用。
SELECT c.id, c.category_name, c.sort_order, c.status, COUNT(p.id) AS product_count
FROM product_category c LEFT JOIN agri_product p ON p.category_id = c.id
GROUP BY c.id, c.category_name, c.sort_order, c.status
ORDER BY c.sort_order, c.id;
SELECT id, category_name FROM product_category WHERE category_name LIKE '%【演示】%';
