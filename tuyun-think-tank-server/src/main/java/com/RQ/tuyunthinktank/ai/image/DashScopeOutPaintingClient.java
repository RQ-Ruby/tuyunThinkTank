package com.RQ.tuyunthinktank.ai.image;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.ai.http.AiHttpClient;
import com.RQ.tuyunthinktank.ai.http.AiHttpException;
import com.RQ.tuyunthinktank.ai.image.model.CreateOutPaintingTaskRequest;
import com.RQ.tuyunthinktank.ai.image.model.CreateOutPaintingTaskResponse;
import com.RQ.tuyunthinktank.ai.image.model.GetOutPaintingTaskResponse;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 阿里云百炼图像扩图出站客户端。 */
@Slf4j
@Component
public class DashScopeOutPaintingClient {

    private final TuyunProperties tuyunProperties;
    private final AiHttpClient httpClient;

    public DashScopeOutPaintingClient(TuyunProperties tuyunProperties, AiHttpClient httpClient) {
        this.tuyunProperties = tuyunProperties;
        this.httpClient = httpClient;
    }

    public CreateOutPaintingTaskResponse createOutPaintingTask(CreateOutPaintingTaskRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "扩图参数为空");
        }
        TuyunProperties.OutPainting config = tuyunProperties.getAi().getOutPainting();
        try {
            String body = httpClient.postJson(config.getCreateTaskUrl(), config.getApiKey(),
                    JSONUtil.toJsonStr(request), 0, Map.of("X-DashScope-Async", "enable"));
            CreateOutPaintingTaskResponse response = JSONUtil.toBean(body, CreateOutPaintingTaskResponse.class);
            String errorCode = response.getCode();
            if (StrUtil.isNotBlank(errorCode)) {
                log.error("AI 扩图失败，errorCode:{}, errorMessage:{}", errorCode, response.getMessage());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 扩图接口响应异常");
            }
            return response;
        } catch (BusinessException e) {
            throw e;
        } catch (AiHttpException e) {
            log.error("AI 扩图请求失败，status={}", e.getStatusCode());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 扩图失败");
        } catch (Exception e) {
            log.error("AI 扩图响应解析失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 扩图失败");
        }
    }

    public GetOutPaintingTaskResponse getOutPaintingTask(String taskId) {
        if (StrUtil.isBlank(taskId)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "任务 id 不能为空");
        }
        TuyunProperties.OutPainting config = tuyunProperties.getAi().getOutPainting();
        try {
            String body = httpClient.getJson(String.format(config.getGetTaskUrl(), taskId), config.getApiKey(), 0);
            GetOutPaintingTaskResponse response = JSONUtil.toBean(body, GetOutPaintingTaskResponse.class);
            if (response.getOutput() != null
                    && response.getOutput().getResults() != null
                    && !response.getOutput().getResults().isEmpty()) {
                String resultUrl = response.getOutput().getResults().get(0).getUrl();
                response.getOutput().setOutputImageUrl(resultUrl);
            }
            return response;
        } catch (AiHttpException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取任务失败");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取任务失败");
        }
    }
}