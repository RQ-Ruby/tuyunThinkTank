package com.RQ.tuyunthinktank.vector;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.model.entity.Picture;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * pgvector 图片向量索引服务。
 *
 * <p>索引按 picture_id 覆盖，外部数据库写入不参与 MySQL 主事务。
 * 同一来源哈希和模型版本只更新修订号，不重复调用模型。</p>
 */
@Slf4j
@Service
public class PictureVectorService {

    @Resource
    private PictureVectorJdbcConfig jdbcConfig;

    @Resource
    private PictureEmbeddingClient embeddingClient;

    @Resource
    private PictureVectorProperties properties;

    /**
     * 判断向量索引是否可用。
     *
     * @return 是否可用
     */
    public boolean isReady() {
        return properties.isEnabled() && jdbcConfig.isReady();
    }

    /**
     * 幂等建立或更新一张图片的向量。
     *
     * @param picture 图片
     * @return 本次使用的向量结果
     */
    public PictureEmbeddingResult indexPicture(Picture picture) {
        JdbcTemplate jdbcTemplate = requireJdbcTemplate();
        if (picture == null || picture.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片信息不能为空");
        }
        String sourceHash = embeddingClient.sourceHash(picture);
        String modelVersion = properties.getModelVersion();
        ExistingVector existing = findExisting(jdbcTemplate, picture.getId());
        if (existing != null && sourceHash.equals(existing.sourceHash)
                && modelVersion.equals(existing.modelVersion)) {
            int revision = picture.getRevision() == null ? 0 : picture.getRevision();
            jdbcTemplate.update("UPDATE picture_embedding SET revision = ?, updated_at = NOW() "
                    + "WHERE picture_id = ?", revision, picture.getId());
            PictureEmbeddingResult reused = new PictureEmbeddingResult();
            reused.setEmbedding(parseVector(existing.embedding));
            reused.setSourceHash(sourceHash);
            reused.setModelVersion(modelVersion);
            reused.setRevision(revision);
            return reused;
        }

        PictureEmbeddingResult result = embeddingClient.embedPicture(picture);
        result.setSourceHash(sourceHash);
        result.setModelVersion(modelVersion);
        String vectorText = formatVector(result.getEmbedding());
        int revision = picture.getRevision() == null ? 0 : picture.getRevision();
        jdbcTemplate.update("INSERT INTO picture_embedding "
                        + "(picture_id, revision, source_hash, model_version, embedding, updated_at) "
                        + "VALUES (?, ?, ?, ?, CAST(? AS vector), NOW()) "
                        + "ON CONFLICT (picture_id) DO UPDATE SET "
                        + "revision = EXCLUDED.revision, source_hash = EXCLUDED.source_hash, "
                        + "model_version = EXCLUDED.model_version, embedding = EXCLUDED.embedding, "
                        + "updated_at = NOW()",
                picture.getId(), revision, result.getSourceHash(), result.getModelVersion(), vectorText);
        log.info("图片向量已更新，pictureId={}, revision={}", picture.getId(), revision);
        return result;
    }

    /**
     * 幂等写入图片向量，语义与 {@link #indexPicture(Picture)} 相同。
     *
     * @param picture 图片
     * @return 本次使用的向量结果
     */
    public PictureEmbeddingResult upsert(Picture picture) {
        return indexPicture(picture);
    }

    /**
     * 删除一张图片的向量。图片被删除、退回或撤下时调用。
     *
     * @param pictureId 图片 ID
     * @return 删除行数
     */
    public int deletePictureVector(Long pictureId) {
        if (pictureId == null) {
            return 0;
        }
        return requireJdbcTemplate().update("DELETE FROM picture_embedding WHERE picture_id = ?", pictureId);
    }

    /**
     * 按多模态查询向量检索候选。
     *
     * @param text        查询文本
     * @param limit       候选数量
     * @param matchReason 返回理由
     * @return 候选列表
     */
    public List<PictureVectorCandidate> searchByText(String text, int limit, String matchReason) {
        List<Double> vector = embeddingClient.embedText(text);
        return searchByVector(vector, limit, null, matchReason);
    }

    /**
     * 按已有图片的当前向量检索候选，并排除原图。
     *
     * @param pictureId   参考图片 ID
     * @param limit       候选数量
     * @param matchReason 返回理由
     * @return 候选列表
     */
    public List<PictureVectorCandidate> searchByPictureId(Long pictureId, int limit, String matchReason) {
        if (pictureId == null) {
            return Collections.emptyList();
        }
        JdbcTemplate jdbcTemplate = requireJdbcTemplate();
        ExistingVector existing = findExisting(jdbcTemplate, pictureId);
        if (existing == null || !properties.getModelVersion().equals(existing.modelVersion)) {
            return Collections.emptyList();
        }
        return searchByVector(parseVector(existing.embedding), limit, pictureId, matchReason);
    }

    /**
     * 按任意向量检索候选。候选权限由调用方基于 MySQL 再次过滤。
     *
     * @param vector      查询向量
     * @param limit       候选数量
     * @param excludeId   需要排除的图片 ID，可为空
     * @param matchReason 返回理由
     * @return 候选列表
     */
    public List<PictureVectorCandidate> searchByVector(List<Double> vector, int limit,
                                                        Long excludeId, String matchReason) {
        JdbcTemplate jdbcTemplate = requireJdbcTemplate();
        String vectorText = formatVector(vector);
        int safeLimit = Math.max(1, Math.min(limit, Math.max(1, properties.getMaxCandidateLimit())));
        String sql = "SELECT picture_id, 1 - (embedding <=> CAST(? AS vector)) AS score "
                + "FROM picture_embedding WHERE model_version = ? ";
        List<Object> args = new ArrayList<>();
        args.add(vectorText);
        args.add(properties.getModelVersion());
        if (excludeId != null) {
            sql += "AND picture_id <> ? ";
            args.add(excludeId);
        }
        sql += "ORDER BY embedding <=> CAST(? AS vector) LIMIT ?";
        args.add(vectorText);
        args.add(safeLimit);
        return jdbcTemplate.query(sql, new RowMapper<PictureVectorCandidate>() {
            @Override
            public PictureVectorCandidate mapRow(ResultSet rs, int rowNum) throws SQLException {
                PictureVectorCandidate candidate = new PictureVectorCandidate();
                candidate.setPictureId(rs.getLong("picture_id"));
                candidate.setScore(rs.getDouble("score"));
                candidate.setMatchReason(matchReason);
                return candidate;
            }
        }, args.toArray());
    }

    private ExistingVector findExisting(JdbcTemplate jdbcTemplate, Long pictureId) {
        List<ExistingVector> rows = jdbcTemplate.query(
                "SELECT revision, source_hash, model_version, embedding::text AS embedding_text "
                        + "FROM picture_embedding WHERE picture_id = ?",
                new RowMapper<ExistingVector>() {
                    @Override
                    public ExistingVector mapRow(ResultSet rs, int rowNum) throws SQLException {
                        ExistingVector row = new ExistingVector();
                        row.revision = rs.getInt("revision");
                        row.sourceHash = rs.getString("source_hash");
                        row.modelVersion = rs.getString("model_version");
                        row.embedding = rs.getString("embedding_text");
                        return row;
                    }
                }, pictureId);
        return CollUtil.isEmpty(rows) ? null : rows.get(0);
    }

    private JdbcTemplate requireJdbcTemplate() {
        if (!isReady()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "pgvector 向量索引未启用");
        }
        return jdbcConfig.getJdbcTemplate();
    }

    private String formatVector(List<Double> vector) {
        if (vector == null || vector.isEmpty()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "向量不能为空");
        }
        if (vector.size() != properties.getDimensions()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,
                    "向量维度不是 " + properties.getDimensions());
        }
        StringBuilder builder = new StringBuilder(vector.size() * 12);
        builder.append('[');
        for (int i = 0; i < vector.size(); i++) {
            Double value = vector.get(i);
            if (value == null || value.isNaN() || value.isInfinite()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "向量包含非法数值");
            }
            if (i > 0) {
                builder.append(',');
            }
            builder.append(value);
        }
        builder.append(']');
        return builder.toString();
    }

    private List<Double> parseVector(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }
        JSONArray array;
        try {
            array = JSONUtil.parseArray(text);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "已存向量格式错误");
        }
        List<Double> vector = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
            vector.add(array.getDouble(i));
        }
        return vector;
    }

    private static class ExistingVector {
        private int revision;
        private String sourceHash;
        private String modelVersion;
        private String embedding;
    }
}