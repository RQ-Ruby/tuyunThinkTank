package com.rq.tuyunthinktank.vector;

import cn.hutool.core.util.StrUtil;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * pgvector 专用 JDBC 配置。
 *
 * <p>使用独立的 DriverManagerDataSource，不接入 Spring 的 MySQL 主数据源，
 * 避免影响原有业务事务和 ShardingSphere 配置。</p>
 */
@Slf4j
@Component
public class PictureVectorJdbcConfig {

    @Resource
    private PictureVectorProperties properties;

    private JdbcTemplate jdbcTemplate;

    /**
     * 启动时按配置创建专用数据源，并幂等初始化 pgvector 表结构。
     */
    @PostConstruct
    public void initialize() {
        if (!properties.isEnabled()) {
            log.info("pgvector 未启用，跳过向量表初始化");
            return;
        }
        if (StrUtil.isBlank(properties.getJdbcUrl()) || StrUtil.isBlank(properties.getUsername())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "pgvector 连接配置不完整");
        }
        int dimensions = properties.getDimensions();
        if (dimensions <= 0 || dimensions > 4096) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "向量维度配置非法");
        }

        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setUrl(properties.getJdbcUrl());
        dataSource.setUsername(properties.getUsername());
        dataSource.setPassword(properties.getPassword());

        JdbcTemplate template = new JdbcTemplate(dataSource);
        template.setQueryTimeout(Math.max(1, properties.getQueryTimeoutSeconds()));
        this.jdbcTemplate = template;
        initializeSchema(dimensions);
        log.info("pgvector 表结构初始化完成");
    }

    /**
     * 初始化 pgvector 扩展、向量表与 HNSW 余弦索引。
     */
    private void initializeSchema(int dimensions) {
        jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS picture_embedding ("
                + "picture_id BIGINT PRIMARY KEY, "
                + "revision INTEGER NOT NULL, "
                + "source_hash VARCHAR(64) NOT NULL, "
                + "model_version VARCHAR(128) NOT NULL, "
                + "embedding vector(" + dimensions + ") NOT NULL, "
                + "updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()"
                + ")");
        jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_picture_embedding_hnsw "
                + "ON picture_embedding USING hnsw (embedding vector_cosine_ops)");
    }

    /**
     * 获取专用 JdbcTemplate。未启用时返回 null。
     *
     * @return pgvector JdbcTemplate
     */
    public JdbcTemplate getJdbcTemplate() {
        return jdbcTemplate;
    }

    /**
     * 判断 pgvector 数据源是否已经可用。
     *
     * @return 是否可用
     */
    public boolean isReady() {
        return jdbcTemplate != null;
    }
}