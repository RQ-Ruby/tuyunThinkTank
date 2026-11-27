-- 三期/四期共用：图片外部索引同步任务
-- 目标：VECTOR（pgvector）/ GRAPH（Neo4j）
CREATE TABLE IF NOT EXISTS `picture_index_sync` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '任务 ID',
    `picture_id` BIGINT NOT NULL COMMENT '图片 ID',
    `target_type` VARCHAR(16) NOT NULL COMMENT 'VECTOR/GRAPH',
    `desired_revision` INT NOT NULL DEFAULT 0 COMMENT '期望同步的图片修订号',
    `processed_revision` INT NULL COMMENT '已成功同步的图片修订号',
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/SUCCESS/FAILED',
    `error_message` VARCHAR(1000) NULL COMMENT '失败原因',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_picture_target` (`picture_id`, `target_type`),
    KEY `idx_status_update` (`status`, `update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图片索引同步任务';

-- 首次上线时的存量补算入口查询索引
-- 图片表已有 reviewStatus、isDraft、updateTime 字段，不重复建索引。
