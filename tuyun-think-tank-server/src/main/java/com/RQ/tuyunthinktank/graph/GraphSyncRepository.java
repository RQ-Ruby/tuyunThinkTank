package com.RQ.tuyunthinktank.graph;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * description: 使用三期四期共用任务表记录图谱同步状态
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Repository
public class GraphSyncRepository {

    private static final String TARGET_GRAPH = "GRAPH";

    /**
     * MySQL 访问模板
     */
    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * 将图谱同步任务标记为处理中
     *
     * @param pictureId 图片 ID
     * @param revision  期望同步修订号
     */
    public void markProcessing(Long pictureId, int revision) {
        String sql = "INSERT INTO picture_index_sync "
                + "(picture_id, target_type, desired_revision, status, error_message, update_time) "
                + "VALUES (?, ?, ?, 'PROCESSING', NULL, CURRENT_TIMESTAMP(3)) "
                + "ON DUPLICATE KEY UPDATE desired_revision = GREATEST(desired_revision, VALUES(desired_revision)), "
                + "status = 'PROCESSING', error_message = NULL, update_time = CURRENT_TIMESTAMP(3)";
        jdbcTemplate.update(sql, pictureId, TARGET_GRAPH, revision);
    }

    /**
     * 将图谱同步任务标记为成功
     *
     * @param pictureId 图片 ID
     * @param revision  已同步修订号
     */
    public void markSuccess(Long pictureId, int revision) {
        String sql = "INSERT INTO picture_index_sync "
                + "(picture_id, target_type, desired_revision, processed_revision, status, error_message, update_time) "
                + "VALUES (?, ?, ?, ?, 'SUCCESS', NULL, CURRENT_TIMESTAMP(3)) "
                + "ON DUPLICATE KEY UPDATE desired_revision = GREATEST(desired_revision, VALUES(desired_revision)), "
                + "processed_revision = GREATEST(COALESCE(processed_revision, 0), VALUES(processed_revision)), "
                + "status = IF(processed_revision >= desired_revision, 'SUCCESS', 'PENDING'), "
                + "error_message = NULL, update_time = CURRENT_TIMESTAMP(3)";
        jdbcTemplate.update(sql, pictureId, TARGET_GRAPH, revision, revision);
    }

    /**
     * 将图谱同步任务标记为失败
     *
     * @param pictureId 图片 ID
     * @param revision  期望同步修订号
     * @param error     失败原因
     */
    public void markFailed(Long pictureId, int revision, String error) {
        String sql = "INSERT INTO picture_index_sync "
                + "(picture_id, target_type, desired_revision, status, error_message, update_time) "
                + "VALUES (?, ?, ?, 'FAILED', ?, CURRENT_TIMESTAMP(3)) "
                + "ON DUPLICATE KEY UPDATE "
                + "status = IF(VALUES(desired_revision) >= desired_revision, 'FAILED', status), "
                + "error_message = IF(VALUES(desired_revision) >= desired_revision, VALUES(error_message), error_message), "
                + "desired_revision = GREATEST(desired_revision, VALUES(desired_revision)), "
                + "update_time = CURRENT_TIMESTAMP(3)";
        jdbcTemplate.update(sql, pictureId, TARGET_GRAPH, revision, abbreviate(error, 1000));
    }

    /**
     * 图片删除后记录图谱清理成功
     *
     * @param pictureId 图片 ID
     */
    public void markRemoved(Long pictureId) {
        String sql = "INSERT INTO picture_index_sync "
                + "(picture_id, target_type, desired_revision, processed_revision, status, error_message, update_time) "
                + "VALUES (?, ?, 0, 0, 'SUCCESS', NULL, CURRENT_TIMESTAMP(3)) "
                + "ON DUPLICATE KEY UPDATE processed_revision = desired_revision, status = 'SUCCESS', "
                + "error_message = NULL, update_time = CURRENT_TIMESTAMP(3)";
        jdbcTemplate.update(sql, pictureId, TARGET_GRAPH);
    }

    /**
     * 查询 GRAPH 同步记录
     *
     * @param status 状态筛选，可为空
     * @param limit  最大记录数
     * @return 按更新时间倒序的记录
     */
    public List<GraphSyncRecord> list(String status, int limit) {
        StringBuilder sql = new StringBuilder("SELECT picture_id, desired_revision, processed_revision, "
                + "status, error_message, update_time FROM picture_index_sync WHERE target_type = ?");
        List<Object> arguments = new ArrayList<>();
        arguments.add(TARGET_GRAPH);
        if (StringUtils.hasText(status)) {
            sql.append(" AND status = ?");
            arguments.add(status);
        }
        sql.append(" ORDER BY update_time DESC LIMIT ?");
        arguments.add(limit);
        return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> {
            GraphSyncRecord record = new GraphSyncRecord();
            record.setPictureId(resultSet.getLong("picture_id"));
            record.setDesiredRevision(resultSet.getInt("desired_revision"));
            int processedRevision = resultSet.getInt("processed_revision");
            record.setProcessedRevision(resultSet.wasNull() ? null : processedRevision);
            record.setStatus(resultSet.getString("status"));
            record.setErrorMessage(resultSet.getString("error_message"));
            record.setUpdateTime(resultSet.getTimestamp("update_time"));
            return record;
        }, arguments.toArray());
    }

    /**
     * 查询需要重试的图谱同步图片 ID
     *
     * @param limit 最大记录数
     * @return 图片 ID 列表
     */
    public List<Long> listFailedPictureIds(int limit) {
        String sql = "SELECT picture_id FROM picture_index_sync "
                + "WHERE target_type = ? AND status = 'FAILED' ORDER BY update_time ASC LIMIT ?";
        return jdbcTemplate.query(sql,
                (resultSet, rowNum) -> resultSet.getLong("picture_id"), TARGET_GRAPH, limit);
    }

    private String abbreviate(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return "未知错误";
        }
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength) + "...";
    }
}
