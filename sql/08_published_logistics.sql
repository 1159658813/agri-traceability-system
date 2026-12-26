-- V1.4 发布后物流增量表。仅在现有 agri_traceability 数据库执行本文件。
USE agri_traceability;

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
