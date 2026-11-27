package com.RQ.tuyunthinktank.graph;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * description: 一条参数化 Cypher 语句
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
public class CypherStatement {

    /**
     * Cypher 文本，参数位置只使用占位符
     */
    private final String statement;

    /**
     * Cypher 参数
     */
    private final Map<String, Object> parameters;

    /**
     * 创建参数化 Cypher 语句
     *
     * @param statement Cypher 文本
     * @param parameters Cypher 参数
     */
    public CypherStatement(String statement, Map<String, Object> parameters) {
        this.statement = statement;
        this.parameters = parameters == null
                ? Collections.<String, Object>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(parameters));
    }

    /**
     * 获取 Cypher 文本
     *
     * @return Cypher 文本
     */
    public String getStatement() {
        return statement;
    }

    /**
     * 获取 Cypher 参数
     *
     * @return 只读参数表
     */
    public Map<String, Object> getParameters() {
        return parameters;
    }
}
