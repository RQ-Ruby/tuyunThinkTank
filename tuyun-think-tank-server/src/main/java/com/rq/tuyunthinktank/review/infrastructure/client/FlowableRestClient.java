package com.rq.tuyunthinktank.review.infrastructure.client;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableDataResponse;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableHistoricActivity;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableHistoricProcessInstance;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableHistoricTask;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableProcessInstance;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableProcessStartRequest;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableTask;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableTaskActionRequest;
import com.rq.tuyunthinktank.review.infrastructure.client.model.FlowableVariable;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Flowable 6.8.0 REST API 的最小客户端。
 *
 * <p>只封装本项目需要的流程部署、实例启动、任务查询、任务完成和历史查询，
 * 不暴露通用 REST 能力，避免业务代码绕过项目约定。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FlowableRestClient {

    private final TuyunProperties properties;
    private final ObjectMapper objectMapper;

    @Qualifier("flowableRestTemplate")
    private final RestTemplate restTemplate;

    private final ReentrantLock deploymentLock = new ReentrantLock();

    public boolean isAvailable() {
        if (!properties.getFlowable().isEnabled()) {
            return false;
        }
        try {
            listProcessDefinitions();
            return true;
        } catch (FlowableRestException e) {
            return false;
        }
    }

    public void ensureProcessDefinition() {
        if (!properties.getFlowable().isEnabled()) {
            return;
        }
        deploymentLock.lock();
        try {
            List<?> definitions = listProcessDefinitions();
            if (!definitions.isEmpty() && deployedDefinitionMatchesCurrent(definitions.get(0))) {
                return;
            }
            deployProcessDefinition();
            if (listProcessDefinitions().isEmpty()) {
                throw new FlowableRestException("审批流程定义部署后仍未生效");
            }
        } finally {
            deploymentLock.unlock();
        }
    }

private boolean deployedDefinitionMatchesCurrent(Object definition) {
        if (!(definition instanceof Map)) {
            return false;
        }
        Object definitionId = ((Map<?, ?>) definition).get("id");
        if (definitionId == null || !StringUtils.hasText(String.valueOf(definitionId))) {
            return false;
        }
        try {
            String resourceDataUrl = uri("/repository/process-definitions/"
                    + definitionId + "/resourcedata").build().encode().toUriString();
            ResponseEntity<byte[]> deployed = restTemplate.exchange(
                    resourceDataUrl, HttpMethod.GET, authEntity(null), byte[].class);
            byte[] local = localProcessDefinitionBytes();
            byte[] remote = deployed.getBody();
            return remote != null && normalizeProcessDefinition(local).equals(normalizeProcessDefinition(remote));
        } catch (Exception e) {
            log.warn("无法比较 Flowable 流程定义版本，将重新部署：{}", e.getMessage());
            return false;
        }
    }

    private byte[] localProcessDefinitionBytes() throws IOException {
        String resourcePath = properties.getFlowable().getProcessDefinitionResource();
        if (resourcePath.startsWith("classpath:")) {
            resourcePath = resourcePath.substring("classpath:".length());
        }
        ClassPathResource resource = new ClassPathResource(resourcePath);
        if (!resource.exists()) {
            throw new IOException("未找到 BPMN 流程文件：" + resourcePath);
        }
        try (java.io.InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }

    private String normalizeProcessDefinition(byte[] content) {
        return new String(content, StandardCharsets.UTF_8).replace("\r\n", "\n").trim();
    }
    public FlowableProcessInstance findActiveProcessByBusinessKey(String businessKey) {
        String url = uri("/runtime/process-instances")
                .queryParam("businessKey", businessKey)
                .queryParam("size", 10)
                .build().encode().toUriString();
        FlowableDataResponse<FlowableProcessInstance> response = getData(url,
                new ParameterizedTypeReference<FlowableDataResponse<FlowableProcessInstance>>() {
                });
        if (response == null || response.getData() == null) {
            return null;
        }
        return response.getData().stream()
                .filter(item -> item != null && !item.isEnded())
                .findFirst()
                .orElse(null);
    }

    public FlowableProcessInstance startProcess(String businessKey, String name, List<FlowableVariable> variables) {
        ensureProcessDefinition();
        FlowableProcessStartRequest request = FlowableProcessStartRequest.builder()
                .processDefinitionKey(properties.getFlowable().getProcessDefinitionKey())
                .businessKey(businessKey)
                .name(name)
                .variables(variables)
                .build();
        try {
            ResponseEntity<FlowableProcessInstance> response = restTemplate.exchange(
                    uri("/runtime/process-instances").build().encode().toUri(),
                    HttpMethod.POST,
                    jsonEntity(request),
                    FlowableProcessInstance.class);
            if (response.getBody() == null) {
                throw new FlowableRestException("审批流程启动未返回实例编号");
            }
            return response.getBody();
        } catch (HttpStatusCodeException e) {
            throw translate(e, "审批流程启动失败");
        } catch (RestClientException e) {
            throw new FlowableRestException("审批流程服务暂不可用，请确认云端 Flowable 服务和 Nacos flowable 配置", e);
        }
    }

    public List<FlowableTask> listActiveTasks(String processInstanceId) {
        if (!StringUtils.hasText(processInstanceId)) {
            return Collections.emptyList();
        }
        String url = uri("/runtime/tasks")
                .queryParam("processInstanceId", processInstanceId)
                .queryParam("size", 100)
                .queryParam("sort", "createTime")
                .queryParam("order", "asc")
                .build().encode().toUriString();
        FlowableDataResponse<FlowableTask> response = getData(url,
                new ParameterizedTypeReference<FlowableDataResponse<FlowableTask>>() {
                });
        return response == null || response.getData() == null
                ? Collections.emptyList() : response.getData();
    }

    public FlowableTask findActiveTask(String processInstanceId, String taskDefinitionKey) {
        return listActiveTasks(processInstanceId).stream()
                .filter(task -> taskDefinitionKey.equals(task.getTaskDefinitionKey()))
                .findFirst()
                .orElse(null);
    }

    public void completeTask(String taskId, List<FlowableVariable> variables) {
        if (!StringUtils.hasText(taskId)) {
            throw new FlowableRestException("当前审核任务不存在，请刷新流程");
        }
        FlowableTaskActionRequest request = FlowableTaskActionRequest.builder()
                .action("complete")
                .variables(variables)
                .build();
        try {
            restTemplate.exchange(uri("/runtime/tasks/" + taskId).build().encode().toUri(),
                    HttpMethod.POST, jsonEntity(request), String.class);
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND || e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new FlowableRestException("当前审核任务已被其他操作处理，请刷新后重试", e);
            }
            throw translate(e, "审批任务提交失败");
        } catch (RestClientException e) {
            throw new FlowableRestException("审批流程服务暂不可用，请确认云端 Flowable 服务和 Nacos flowable 配置", e);
        }
    }

    public FlowableProcessInstance getRuntimeProcessInstance(String processInstanceId) {
        if (!StringUtils.hasText(processInstanceId)) {
            return null;
        }
        try {
            ResponseEntity<FlowableProcessInstance> response = restTemplate.exchange(
                    uri("/runtime/process-instances/" + processInstanceId).build().encode().toUri(),
                    HttpMethod.GET,
                    authEntity(null),
                    FlowableProcessInstance.class);
            return response.getBody();
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            throw translate(e, "审批流程实例查询失败");
        } catch (RestClientException e) {
            throw new FlowableRestException("审批流程服务暂不可用，请确认云端 Flowable 服务和 Nacos flowable 配置", e);
        }
    }

    public FlowableHistoricProcessInstance getHistoricProcessInstance(String processInstanceId) {
        if (!StringUtils.hasText(processInstanceId)) {
            return null;
        }
        try {
            ResponseEntity<FlowableHistoricProcessInstance> response = restTemplate.exchange(
                    uri("/history/historic-process-instances/" + processInstanceId).build().encode().toUri(),
                    HttpMethod.GET,
                    authEntity(null),
                    FlowableHistoricProcessInstance.class);
            return response.getBody();
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return null;
            }
            throw translate(e, "审批流程历史查询失败");
        } catch (RestClientException e) {
            throw new FlowableRestException("审批流程服务暂不可用，请确认云端 Flowable 服务和 Nacos flowable 配置", e);
        }
    }

    public List<FlowableHistoricTask> listHistoricTasks(String processInstanceId) {
        if (!StringUtils.hasText(processInstanceId)) {
            return Collections.emptyList();
        }
        String url = uri("/history/historic-task-instances")
                .queryParam("processInstanceId", processInstanceId)
                .queryParam("includeProcessVariables", true)
                .queryParam("size", 200)
                .queryParam("sort", "startTime")
                .queryParam("order", "asc")
                .build().encode().toUriString();
        FlowableDataResponse<FlowableHistoricTask> response = getData(url,
                new ParameterizedTypeReference<FlowableDataResponse<FlowableHistoricTask>>() {
                });
        return response == null || response.getData() == null
                ? Collections.emptyList() : response.getData();
    }

    public List<FlowableHistoricActivity> listHistoricActivities(String processInstanceId) {
        if (!StringUtils.hasText(processInstanceId)) {
            return Collections.emptyList();
        }
        String url = uri("/history/historic-activity-instances")
                .queryParam("processInstanceId", processInstanceId)
                .queryParam("size", 200)
                .build().encode().toUriString();
        FlowableDataResponse<FlowableHistoricActivity> response = getData(url,
                new ParameterizedTypeReference<FlowableDataResponse<FlowableHistoricActivity>>() {
                });
        return response == null || response.getData() == null
                ? Collections.emptyList() : response.getData();
    }

    public String findEndActivityId(String processInstanceId) {
        List<FlowableHistoricActivity> activities = listHistoricActivities(processInstanceId);
        for (int i = activities.size() - 1; i >= 0; i--) {
            FlowableHistoricActivity activity = activities.get(i);
            if ("endEvent".equals(activity.getActivityType())) {
                return activity.getActivityId();
            }
        }
        return null;
    }

    private List<?> listProcessDefinitions() {
        String url = uri("/repository/process-definitions")
                .queryParam("key", properties.getFlowable().getProcessDefinitionKey())
                .queryParam("latest", true)
                .queryParam("size", 10)
                .build().encode().toUriString();
        FlowableDataResponse<Map> response = getData(url,
                new ParameterizedTypeReference<FlowableDataResponse<Map>>() {
                });
        return response == null || response.getData() == null ? Collections.emptyList() : response.getData();
    }

    private void deployProcessDefinition() {
        String resourcePath = properties.getFlowable().getProcessDefinitionResource();
        if (resourcePath.startsWith("classpath:")) {
            resourcePath = resourcePath.substring("classpath:".length());
        }
        ClassPathResource bpmnResource = new ClassPathResource(resourcePath);
        if (!bpmnResource.exists()) {
            throw new FlowableRestException("未找到 BPMN 流程文件：" + resourcePath);
        }
        try {
            byte[] bytes = bpmnResource.getInputStream().readAllBytes();
            ByteArrayResource multipartResource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return "picture-approval.bpmn20.xml";
                }
            };
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", multipartResource);
            HttpHeaders headers = authHeaders(MediaType.MULTIPART_FORM_DATA);
            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            String url = uri("/repository/deployments")
                    .queryParam("deploymentName", properties.getFlowable().getProcessDefinitionName())
                    .build().encode().toUriString();
            restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
            log.info("Flowable 审批流程定义已部署，key={}", properties.getFlowable().getProcessDefinitionKey());
        } catch (IOException e) {
            throw new FlowableRestException("读取 BPMN 流程文件失败", e);
        } catch (HttpStatusCodeException e) {
            throw translate(e, "BPMN 流程定义部署失败");
        } catch (RestClientException e) {
            throw new FlowableRestException("审批流程服务暂不可用，请确认云端 Flowable 服务和 Nacos flowable 配置", e);
        }
    }

    private <T> T getData(String url, ParameterizedTypeReference<T> type) {
        try {
            ResponseEntity<T> response = restTemplate.exchange(url, HttpMethod.GET, authEntity(null), type);
            return response.getBody();
        } catch (HttpStatusCodeException e) {
            throw translate(e, "Flowable 查询失败");
        } catch (RestClientException e) {
            throw new FlowableRestException("审批流程服务暂不可用，请确认云端 Flowable 服务和 Nacos flowable 配置", e);
        }
    }

    private HttpEntity<Void> authEntity(MediaType contentType) {
        return new HttpEntity<>(authHeaders(contentType));
    }

    private <T> HttpEntity<T> jsonEntity(T body) {
        return new HttpEntity<>(body, authHeaders(MediaType.APPLICATION_JSON));
    }

    private HttpHeaders authHeaders(MediaType contentType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(properties.getFlowable().getUsername(), properties.getFlowable().getPassword());
        if (contentType != null) {
            headers.setContentType(contentType);
        }
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        return headers;
    }

    private UriComponentsBuilder uri(String path) {
        String baseUrl = properties.getFlowable().getBaseUrl();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return UriComponentsBuilder.fromHttpUrl(baseUrl).path(path);
    }

    private FlowableRestException translate(HttpStatusCodeException e, String fallback) {
        String message = extractMessage(e);
        if (!StringUtils.hasText(message)) {
            message = fallback;
        }
        return new FlowableRestException(message, e);
    }

    private String extractMessage(HttpStatusCodeException e) {
        try {
            JsonNode root = objectMapper.readTree(e.getResponseBodyAsString(StandardCharsets.UTF_8));
            if (root.hasNonNull("message")) {
                return root.get("message").asText();
            }
            if (root.hasNonNull("error")) {
                return root.get("error").asText();
            }
        } catch (Exception ignored) {
            // 供应商错误页不一定是 JSON，回退到固定提示。
        }
        return null;
    }
}
