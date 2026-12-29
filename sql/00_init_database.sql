-- 田野档案：全新数据库一键初始化（MySQL 8.0.36）
-- 来源：01/02/03/04/05/08/09；不导入历史业务数据，也不执行 07/12 清理。
-- 适用于新安装，不是旧库结构迁移脚本。已有数据库请先备份并按实际版本迁移。
-- 不创建默认账号；首次运行后端由 AdminBootstrap 创建管理员。
-- UTF-8 编码；请由 MySQL 客户端执行整个文件。
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS agri_traceability
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE agri_traceability;

-- 一、业务表（按外键依赖顺序创建）
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL COMMENT '只保存加盐哈希，禁止存明文密码',
    display_name VARCHAR(80) NOT NULL,
    role_code VARCHAR(20) NOT NULL DEFAULT 'FARMER' COMMENT 'ADMIN/FARMER',
    phone VARCHAR(30) DEFAULT NULL COMMENT '仅后台使用，不对消费者公开',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username),
    KEY idx_sys_user_role (role_code),
    CONSTRAINT chk_sys_user_role CHECK (role_code IN ('ADMIN', 'FARMER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台用户';

CREATE TABLE IF NOT EXISTS planting_base (
    id BIGINT NOT NULL AUTO_INCREMENT,
    owner_id BIGINT NULL,
    base_name VARCHAR(100) NOT NULL,
    province VARCHAR(50) NOT NULL,
    city VARCHAR(50) NOT NULL,
    district VARCHAR(50) DEFAULT NULL,
    address VARCHAR(255) NOT NULL,
    area_mu DECIMAL(10,2) DEFAULT NULL,
    description VARCHAR(500) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_base_region (province, city),
    KEY idx_planting_base_owner (owner_id),
    CONSTRAINT fk_planting_base_owner FOREIGN KEY (owner_id) REFERENCES sys_user(id),
    CONSTRAINT chk_base_area CHECK (area_mu IS NULL OR area_mu >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种植基地';

CREATE TABLE IF NOT EXISTS product_category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_name VARCHAR(60) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_category_name (category_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='农产品分类';

CREATE TABLE IF NOT EXISTS agri_product (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    product_name VARCHAR(100) NOT NULL,
    variety VARCHAR(100) DEFAULT NULL,
    description TEXT DEFAULT NULL,
    cover_image_url VARCHAR(500) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_agri_product_category (category_id),
    KEY idx_agri_product_owner (owner_id),
    CONSTRAINT fk_agri_product_category FOREIGN KEY (category_id) REFERENCES product_category(id),
    CONSTRAINT fk_agri_product_owner FOREIGN KEY (owner_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='农产品档案';

CREATE TABLE IF NOT EXISTS trace_batch (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_no VARCHAR(60) NOT NULL COMMENT '内部批次编号',
    trace_code VARCHAR(80) NOT NULL COMMENT '公开查询码，由服务端生成，不直接使用主键',
    product_id BIGINT NOT NULL,
    base_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    planting_date DATE DEFAULT NULL,
    planned_harvest_date DATE DEFAULT NULL,
    estimated_quantity_kg DECIMAL(12,2) DEFAULT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/SUBMITTED/PUBLISHED/REJECTED',
    remark VARCHAR(500) DEFAULT NULL,
    published_at DATETIME DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_trace_batch_no (batch_no),
    UNIQUE KEY uk_trace_batch_code (trace_code),
    KEY idx_trace_batch_product (product_id),
    KEY idx_trace_batch_base (base_id),
    KEY idx_trace_batch_owner_status (owner_id, status),
    CONSTRAINT fk_trace_batch_product FOREIGN KEY (product_id) REFERENCES agri_product(id),
    CONSTRAINT fk_trace_batch_base FOREIGN KEY (base_id) REFERENCES planting_base(id),
    CONSTRAINT fk_trace_batch_owner FOREIGN KEY (owner_id) REFERENCES sys_user(id),
    CONSTRAINT chk_trace_batch_status CHECK (status IN ('DRAFT','SUBMITTED','PUBLISHED','REJECTED')),
    CONSTRAINT chk_trace_batch_quantity CHECK (estimated_quantity_kg IS NULL OR estimated_quantity_kg >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='溯源批次';

CREATE TABLE IF NOT EXISTS farm_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    operation_type VARCHAR(40) NOT NULL COMMENT '施肥/灌溉/病虫害防治等，由业务字典约束',
    operated_at DATETIME NOT NULL,
    description VARCHAR(1000) NOT NULL,
    operator_name VARCHAR(80) DEFAULT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_farm_record_batch_time (batch_id, operated_at),
    CONSTRAINT fk_farm_record_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id),
    CONSTRAINT fk_farm_record_user FOREIGN KEY (created_by) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='种植与农事记录';

CREATE TABLE IF NOT EXISTS harvest_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    harvested_at DATETIME NOT NULL,
    quantity_kg DECIMAL(12,2) NOT NULL,
    grade VARCHAR(40) DEFAULT NULL,
    remark VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_harvest_record_batch_time (batch_id, harvested_at),
    CONSTRAINT fk_harvest_record_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id),
    CONSTRAINT chk_harvest_quantity CHECK (quantity_kg > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采收记录';

CREATE TABLE IF NOT EXISTS quality_inspection (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    inspected_at DATETIME NOT NULL,
    inspection_item VARCHAR(150) NOT NULL,
    inspection_org VARCHAR(150) DEFAULT NULL,
    report_no VARCHAR(100) DEFAULT NULL,
    conclusion VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PASS/FAIL',
    remark VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_quality_inspection_batch (batch_id, inspected_at),
    CONSTRAINT fk_quality_inspection_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id),
    CONSTRAINT chk_quality_inspection_result CHECK (conclusion IN ('PENDING','PASS','FAIL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次质检记录';

CREATE TABLE IF NOT EXISTS circulation_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    event_at DATETIME NOT NULL,
    from_place VARCHAR(150) DEFAULT NULL,
    to_place VARCHAR(150) DEFAULT NULL,
    operator_name VARCHAR(80) DEFAULT NULL,
    logistics_no VARCHAR(100) DEFAULT NULL,
    remark VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_circulation_record_batch_time (batch_id, event_at),
    CONSTRAINT fk_circulation_record_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流通事件记录';

CREATE TABLE IF NOT EXISTS trace_attachment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    related_type VARCHAR(40) NOT NULL COMMENT 'BATCH/FARM/HARVEST/QUALITY/CIRCULATION',
    related_id BIGINT DEFAULT NULL COMMENT '关联对应记录ID，按类型在业务层核验',
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    file_type VARCHAR(40) NOT NULL,
    public_visible TINYINT NOT NULL DEFAULT 0,
    uploaded_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_trace_attachment_batch (batch_id),
    KEY idx_trace_attachment_relation (related_type, related_id),
    CONSTRAINT fk_trace_attachment_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id),
    CONSTRAINT fk_trace_attachment_user FOREIGN KEY (uploaded_by) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='溯源资料附件';

CREATE TABLE IF NOT EXISTS origin_profile (
    id BIGINT NOT NULL AUTO_INCREMENT,
    base_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    climate_info VARCHAR(500) DEFAULT NULL,
    soil_info VARCHAR(500) DEFAULT NULL,
    flavor_note VARCHAR(500) DEFAULT NULL COMMENT '一般性风味介绍，非具体批次实测结果',
    feature_tags VARCHAR(255) DEFAULT NULL COMMENT 'V1以逗号分隔简化管理',
    information_source VARCHAR(500) DEFAULT NULL COMMENT '介绍信息来源',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_origin_profile_combo (base_id, product_id),
    CONSTRAINT fk_origin_profile_base FOREIGN KEY (base_id) REFERENCES planting_base(id),
    CONSTRAINT fk_origin_profile_product FOREIGN KEY (product_id) REFERENCES agri_product(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产地与品种特色';

CREATE TABLE IF NOT EXISTS batch_audit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    decision VARCHAR(20) NOT NULL COMMENT 'APPROVE/REJECT',
    comment VARCHAR(500) DEFAULT NULL,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_batch_audit_batch_time (batch_id, reviewed_at),
    CONSTRAINT fk_batch_audit_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id),
    CONSTRAINT fk_batch_audit_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user(id),
    CONSTRAINT chk_batch_audit_decision CHECK (decision IN ('APPROVE','REJECT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次审核记录';

CREATE TABLE IF NOT EXISTS completeness_rule (
    id BIGINT NOT NULL AUTO_INCREMENT,
    rule_key VARCHAR(80) NOT NULL,
    stage_code VARCHAR(40) NOT NULL,
    rule_name VARCHAR(120) NOT NULL,
    weight DECIMAL(5,2) NOT NULL,
    required_flag TINYINT NOT NULL DEFAULT 1,
    enabled TINYINT NOT NULL DEFAULT 1,
    rule_description VARCHAR(500) DEFAULT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_completeness_rule_key (rule_key),
    CONSTRAINT chk_completeness_rule_weight CHECK (weight >= 0 AND weight <= 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='溯源信息完整性规则';

CREATE TABLE IF NOT EXISTS completeness_result (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    rule_version VARCHAR(40) NOT NULL,
    score DECIMAL(5,2) NOT NULL,
    missing_items JSON NOT NULL COMMENT '缺失项目代码和提示信息',
    evaluated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_completeness_result_batch_time (batch_id, evaluated_at),
    CONSTRAINT fk_completeness_result_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id),
    CONSTRAINT chk_completeness_score CHECK (score >= 0 AND score <= 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='完整性评价记录';

CREATE TABLE IF NOT EXISTS farmer_application (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '申请ID',
    applicant_id BIGINT NOT NULL COMMENT '申请账号ID，关联sys_user',
    applicant_type VARCHAR(20) NOT NULL COMMENT 'INDIVIDUAL或COOPERATIVE',
    organization_name VARCHAR(120) DEFAULT NULL COMMENT '合作社/经营主体名称（个人农户可为空）',
    contact_name VARCHAR(80) NOT NULL COMMENT '联系人',
    contact_phone VARCHAR(30) NOT NULL COMMENT '联系电话',
    farming_location VARCHAR(255) NOT NULL COMMENT '生产经营地区（描述）',
    proof_type VARCHAR(40) NOT NULL COMMENT '资质材料类型',
    proof_file_path VARCHAR(500) NOT NULL COMMENT '私有文件存储路径，不可直接作为公开URL',
    application_note VARCHAR(500) DEFAULT NULL COMMENT '申请说明',
    review_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    reviewer_id BIGINT DEFAULT NULL COMMENT '审核管理员ID',
    review_comment VARCHAR(500) DEFAULT NULL COMMENT '审核意见',
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    reviewed_at DATETIME DEFAULT NULL COMMENT '审核时间',
    PRIMARY KEY (id),
    KEY idx_farm_apply_user_time (applicant_id, submitted_at),
    KEY idx_farm_apply_status_time (review_status, submitted_at),
    CONSTRAINT fk_farm_apply_user FOREIGN KEY (applicant_id) REFERENCES sys_user(id),
    CONSTRAINT fk_farm_apply_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user(id),
    CONSTRAINT chk_farm_apply_type CHECK (applicant_type IN ('INDIVIDUAL','COOPERATIVE')),
    CONSTRAINT chk_farm_apply_status CHECK (review_status IN ('PENDING','APPROVED','REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='农户资质审核申请';

CREATE TABLE IF NOT EXISTS sys_notice (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '公告ID',
    title VARCHAR(150) NOT NULL COMMENT '公告标题',
    content TEXT NOT NULL COMMENT '公告正文',
    notice_type VARCHAR(20) NOT NULL DEFAULT 'GENERAL' COMMENT 'GENERAL/POLICY/MAINTENANCE',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/WITHDRAWN',
    is_top TINYINT NOT NULL DEFAULT 0 COMMENT '是否置顶',
    published_at DATETIME DEFAULT NULL COMMENT '首次公开发布时间',
    expires_at DATETIME DEFAULT NULL COMMENT '过期时间；空表示不设过期时间',
    created_by BIGINT NOT NULL COMMENT '创建管理员ID',
    updated_by BIGINT DEFAULT NULL COMMENT '最后修改管理员ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_notice_public (status, is_top, published_at),
    CONSTRAINT fk_notice_creator FOREIGN KEY (created_by) REFERENCES sys_user(id),
    CONSTRAINT fk_notice_updater FOREIGN KEY (updated_by) REFERENCES sys_user(id),
    CONSTRAINT chk_notice_type CHECK (notice_type IN ('GENERAL','POLICY','MAINTENANCE')),
    CONSTRAINT chk_notice_status CHECK (status IN ('DRAFT','PUBLISHED','WITHDRAWN')),
    CONSTRAINT chk_notice_top CHECK (is_top IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台公告';

CREATE TABLE IF NOT EXISTS published_logistics_event (
                                                         id BIGINT NOT NULL AUTO_INCREMENT,
                                                         batch_id BIGINT NOT NULL,
                                                         event_type VARCHAR(40) NOT NULL,
    event_at DATETIME NOT NULL COMMENT '物流事件实际发生时间',
    public_city VARCHAR(24) NOT NULL COMMENT '农户登记的公开城市，不存详细地址',
    detail_place VARCHAR(150) DEFAULT NULL COMMENT '仅农户内部查看',
    logistics_no VARCHAR(100) DEFAULT NULL,
    remark VARCHAR(500) DEFAULT NULL,
    created_by BIGINT NOT NULL COMMENT '服务端从登录账号取得',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '服务端实际录入时间',
    request_key CHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '避免网络重试重复写入',
    PRIMARY KEY (id),
    UNIQUE KEY uk_published_logistics_request (batch_id, request_key),
    KEY idx_published_logistics_time (batch_id, event_at, id),
    KEY idx_published_logistics_creator (created_by),
    CONSTRAINT fk_published_logistics_batch FOREIGN KEY (batch_id) REFERENCES trace_batch(id),
    CONSTRAINT fk_published_logistics_creator FOREIGN KEY (created_by) REFERENCES sys_user(id),
    CONSTRAINT chk_published_logistics_type CHECK (event_type IN ('包装','出库','运输','到达','签收','其他'))
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发布后追加物流记录，不参与原审核评分快照';

-- 二、必需字典：仅补缺，不重置已有权重、排序或启用状态
START TRANSACTION;
INSERT INTO completeness_rule (rule_key, stage_code, rule_name, weight, rule_description)
VALUES
('BASE_INFO', 'BASE', '关联有效种植基地', 15, '批次已关联有效基地且地点信息完整'),
('PRODUCT_INFO', 'BASE', '关联有效农产品', 10, '批次已关联农产品且品种资料完整'),
('FARM_RECORD', 'FARM', '农事记录', 20, '至少有一条包含日期和内容的农事记录'),
('HARVEST_RECORD', 'HARVEST', '采收记录', 20, '至少一条有效采收日期及数量记录'),
('QUALITY_RECORD', 'QUALITY', '质检记录', 20, '质检项目与结论记录完整；不代表检测合格'),
('CIRCULATION_RECORD', 'CIRCULATION', '流通记录', 15, '至少一条有效流通事件记录')
ON DUPLICATE KEY UPDATE rule_key = VALUES(rule_key);

INSERT INTO product_category (category_name, sort_order, status)
VALUES
('浆果类', 10, 1),
('柑橘类', 20, 1),
('仁果类', 30, 1),
('茶叶类', 40, 1),
('谷物类', 50, 1),
('杂粮类', 60, 1),
('豆类', 70, 1),
('薯芋类', 80, 1),
('油料类', 90, 1),
('糖料类', 100, 1),
('叶菜类', 110, 1),
('根菜类', 120, 1),
('茎菜类', 130, 1),
('花菜类', 140, 1),
('茄果类', 150, 1),
('瓜菜类', 160, 1),
('鲜豆荚类', 170, 1),
('葱蒜类', 180, 1),
('水生蔬菜类', 190, 1),
('核果类', 200, 1),
('热带及亚热带水果类', 210, 1),
('瓜果类', 220, 1),
('坚果类', 230, 1),
('食用菌类', 240, 1),
('香辛料类', 250, 1),
('咖啡及可可类', 260, 1),
('药用植物类', 270, 1),
('食用花卉类', 280, 1),
('纤维作物类', 290, 1),
('其他种植农产品', 300, 1)
ON DUPLICATE KEY UPDATE category_name = VALUES(category_name);
COMMIT;

-- 三、安装检查（全新库：17 张表，30 个分类，6 条规则，权重 100，0 个账号）
SELECT COUNT(*) AS table_count FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE';
SELECT COUNT(*) AS category_count FROM product_category;
SELECT COUNT(*) AS rule_count, SUM(weight) AS total_weight FROM completeness_rule
WHERE enabled = 1 AND required_flag = 1;
SELECT COUNT(*) AS user_count FROM sys_user;
