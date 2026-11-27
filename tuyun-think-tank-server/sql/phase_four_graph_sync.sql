-- 四期：Neo4j 图谱同步补充索引
-- 说明：三期/四期已共用 picture_index_sync 任务表，本文件不重复建表，只补充 GRAPH 状态筛选索引。
-- 前置脚本：tuyun-think-tank-server/sql/phase_three_four_index_sync.sql

SET @graph_index_exists = (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'picture_index_sync'
      AND index_name = 'idx_target_status_update'
);

SET @graph_index_sql = IF(
    @graph_index_exists = 0,
    'ALTER TABLE `picture_index_sync` ADD INDEX `idx_target_status_update` (`target_type`, `status`, `update_time`)',
    'SELECT 1'
);

PREPARE graph_index_statement FROM @graph_index_sql;
EXECUTE graph_index_statement;
DEALLOCATE PREPARE graph_index_statement;
