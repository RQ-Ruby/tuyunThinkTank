package com.RQ.tuyunthinktank.graph;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * description: 通过 Neo4j 5 HTTP 事务端点执行参数化 Cypher，不依赖 Neo4j Java Driver
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Slf4j
@Component
public class Neo4jHttpClient {

    private static final int MIN_TIMEOUT_MS = 500;

    /**
     * 图谱访问配置
     */
    private final PictureGraphProperties properties;

    /**
     * JSON 转换器
     */
    private final ObjectMapper objectMapper;

    /**
     * Neo4j HTTP 客户端
     */
    private final RestTemplate restTemplate;

    /**
     * 创建 Neo4j HTTP 客户端
     *
     * @param properties   图谱配置
     * @param objectMapper JSON 转换器
     */
    public Neo4jHttpClient(PictureGraphProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        int timeoutMs = Math.max(MIN_TIMEOUT_MS, properties.getTimeoutMs());
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);
        this.restTemplate = new RestTemplate(requestFactory);
    }

    /**
     * 执行一条参数化 Cypher 并返回行结果
     *
     * @param cypher      Cypher 文本
     * @param parameters  参数表
     * @return 以列名映射的行结果
     */
    public List<Map<String, Object>> execute(String cypher, Map<String, Object> parameters) {
        List<CypherResult> results = executeRaw(Collections.singletonList(new CypherStatement(cypher, parameters)));
        if (results.isEmpty()) {
            return Collections.emptyList();
        }
        return results.get(0).getRows();
    }

    /**
     * 在一个 Neo4j 事务中执行多条参数化 Cypher
     *
     * @param statements Cypher 语句列表
     */
    public void executeTransaction(List<CypherStatement> statements) {
        executeRaw(statements);
    }

    /**
     * 判断图谱功能是否启用
     *
     * @return 是否启用
     */
    public boolean isEnabled() {
        return properties.isEnabled();
    }

    private List<CypherResult> executeRaw(List<CypherStatement> statements) {
        if (!properties.isEnabled()) {
            throw new PictureGraphException("图谱功能未启用");
        }
        if (statements == null || statements.isEmpty()) {
            return Collections.emptyList();
        }
        validateConfiguration();

        List<Map<String, Object>> requestStatements = new ArrayList<>();
        for (CypherStatement statement : statements) {
            if (!StringUtils.hasText(statement.getStatement())) {
                throw new PictureGraphException("Cypher 语句不能为空");
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("statement", statement.getStatement());
            item.put("parameters", statement.getParameters());
            item.put("resultDataContents", Collections.singletonList("row"));
            requestStatements.add(item);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("statements", requestStatements);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        String credential = properties.getUsername() + ":" + properties.getPassword();
        String basicToken = Base64.getEncoder().encodeToString(credential.getBytes(StandardCharsets.UTF_8));
        headers.set(HttpHeaders.AUTHORIZATION, "Basic " + basicToken);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    buildCommitUrl(), HttpMethod.POST, entity, JsonNode.class);
            JsonNode responseBody = response.getBody();
            if (responseBody == null) {
                throw new PictureGraphException("Neo4j 返回空响应");
            }
            return parseResponse(responseBody);
        } catch (PictureGraphException e) {
            throw e;
        } catch (HttpStatusCodeException e) {
            String detail = abbreviate(e.getResponseBodyAsString(), 500);
            log.warn("Neo4j HTTP 调用失败，status={}，database={}", e.getRawStatusCode(), properties.getDatabase());
            throw new PictureGraphException("Neo4j 请求失败，状态码 " + e.getRawStatusCode()
                    + (StringUtils.hasText(detail) ? "：" + detail : ""), e);
        } catch (RestClientException e) {
            log.warn("Neo4j HTTP 调用异常，database={}", properties.getDatabase(), e);
            throw new PictureGraphException("Neo4j 连接失败，请检查云端 Neo4j 服务和 Nacos graph 配置", e);
        } catch (RuntimeException e) {
            throw new PictureGraphException("Neo4j 响应处理失败", e);
        }
    }

    private List<CypherResult> parseResponse(JsonNode responseBody) {
        JsonNode errors = responseBody.path("errors");
        if (errors.isArray() && errors.size() > 0) {
            StringJoiner messageJoiner = new StringJoiner("；");
            for (JsonNode error : errors) {
                String code = error.path("code").asText("");
                String message = error.path("message").asText("");
                messageJoiner.add(code + " " + message);
            }
            throw new PictureGraphException("Neo4j 执行失败：" + abbreviate(messageJoiner.toString(), 600));
        }

        List<CypherResult> results = new ArrayList<>();
        JsonNode resultNodes = responseBody.path("results");
        if (!resultNodes.isArray()) {
            return results;
        }
        for (JsonNode resultNode : resultNodes) {
            List<String> columns = new ArrayList<>();
            for (JsonNode columnNode : resultNode.path("columns")) {
                columns.add(columnNode.asText());
            }
            List<Map<String, Object>> rows = new ArrayList<>();
            for (JsonNode dataNode : resultNode.path("data")) {
                JsonNode rowNode = dataNode.path("row");
                Map<String, Object> row = new LinkedHashMap<>();
                for (int index = 0; index < columns.size() && index < rowNode.size(); index++) {
                    row.put(columns.get(index), objectMapper.convertValue(rowNode.get(index), Object.class));
                }
                rows.add(row);
            }
            results.add(new CypherResult(columns, rows));
        }
        return results;
    }

    private String buildCommitUrl() {
        String baseUrl = properties.getHttpUrl().trim();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/db/" + properties.getDatabase().trim() + "/tx/commit";
    }

    private void validateConfiguration() {
        if (!StringUtils.hasText(properties.getHttpUrl())) {
            throw new PictureGraphException("未配置 Neo4j HTTP 地址");
        }
        if (!StringUtils.hasText(properties.getUsername()) || !StringUtils.hasText(properties.getPassword())) {
            throw new PictureGraphException("未配置 Neo4j 用户名或密码");
        }
        if (!StringUtils.hasText(properties.getDatabase())
                || !properties.getDatabase().trim().matches("[A-Za-z0-9_]+")) {
            throw new PictureGraphException("Neo4j 数据库名称不合法");
        }
    }

    private String abbreviate(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength) + "...";
    }

    /**
     * 单条语句的执行结果
     */
    private static class CypherResult {

        /**
         * 返回列
         */
        private final List<String> columns;

        /**
         * 返回行
         */
        private final List<Map<String, Object>> rows;

        private CypherResult(List<String> columns, List<Map<String, Object>> rows) {
            this.columns = columns;
            this.rows = rows;
        }

        private List<Map<String, Object>> getRows() {
            return rows;
        }
    }
}
