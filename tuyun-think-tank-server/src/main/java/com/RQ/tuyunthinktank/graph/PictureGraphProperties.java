package com.RQ.tuyunthinktank.graph;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * description: 四期 Neo4j 图谱访问配置
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
@Component
@ConfigurationProperties(prefix = "tuyun.graph")
public class PictureGraphProperties {

    /**
     * 是否启用图谱查询与同步
     */
    private boolean enabled = true;

    /**
     * Neo4j HTTP 服务地址
     */
    private String httpUrl = "http://localhost:7474";

    /**
     * Neo4j 用户名
     */
    private String username = "neo4j";

    /**
     * Neo4j 密码，仅从配置读取，不写入日志
     */
    private String password;

    /**
     * Neo4j 数据库名称
     */
    private String database = "neo4j";

    /**
     * HTTP 连接和读取超时，单位毫秒
     */
    private int timeoutMs = 5000;
}
