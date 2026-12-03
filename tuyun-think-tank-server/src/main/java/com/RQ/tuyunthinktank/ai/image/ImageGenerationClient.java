package com.RQ.tuyunthinktank.ai.image;

/** 图像生成出站端口。 */
public interface ImageGenerationClient {
    byte[] generate(ImageGenerationRequest request) throws Exception;
}