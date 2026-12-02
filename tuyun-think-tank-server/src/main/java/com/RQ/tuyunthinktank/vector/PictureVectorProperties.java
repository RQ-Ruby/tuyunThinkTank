package com.RQ.tuyunthinktank.vector;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 三期向量索引配置。
 *
 * <p>该配置只用于独立的 pgvector 数据源，不影响项目原有 MySQL 主数据源。</p>
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "tuyun.vector")
public class PictureVectorProperties {

    /**
     * pgvector 数据库连接地址，例如 jdbc:postgresql://host:5432/db。
     */
    private String jdbcUrl;

    /**
     * pgvector 数据库用户名。
     */
    private String username;

    /**
     * pgvector 数据库密码。配置值只由 Spring 绑定，不写入日志。
     */
    private String password;

    /**
     * 多模态向量维度。
     */
    private int dimensions = 1536;

    /**
     * 向量模型版本标识。
     */
    private String modelVersion = "qwen3-vl-embedding";

    /**
     * 是否启用向量索引。没有部署 pgvector 时保持 false。
     */
    private boolean enabled;

    /**
     * 候选扩批倍数，用于权限过滤后仍能继续取候选。
     */
    private int candidateMultiplier = 4;

    /**
     * 单次检索最多取的候选数。
     */
    private int maxCandidateLimit = 1000;

    /**
     * PostgreSQL 查询超时时间，单位秒。
     */
    private int queryTimeoutSeconds = 30;

    /**
     * 画面描述查询理解模型超时时间，单位毫秒。
     */
    private int queryUnderstandingTimeoutMs = 8000;

    /**
     * AI 综合检索最终交给视觉模型复核的候选数量。
     */
    private int aiRerankLimit = 16;

    /**
     * AI 综合检索保留候选的最低视觉匹配分，范围 0 到 100。
     */
    private int aiRerankMinScore = 55;

    /**
     * AI 视觉复核请求超时时间，单位毫秒。
     */
    private int aiRerankTimeoutMs = 60000;
}
