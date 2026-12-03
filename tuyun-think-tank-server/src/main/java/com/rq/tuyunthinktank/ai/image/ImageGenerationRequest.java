package com.rq.tuyunthinktank.ai.image;

/** 与供应商无关的图像生成请求。 */
public record ImageGenerationRequest(
        String baseUrl,
        String apiKey,
        String model,
        String prompt,
        String referenceImage,
        String size,
        int timeoutMs
) {
}