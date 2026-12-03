package com.RQ.tuyunthinktank.ai.image;

import com.RQ.tuyunthinktank.ai.http.AiHttpClient;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashScopeImageGenerationClientTest {

    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<String> path = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = "{\"data\":[{\"b64_json\":\"AQID\"}]}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1";
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void generateKeepsDashScopeRequestAndDecodesBase64Image() throws Exception {
        TuyunProperties.ImageGeneration config = new TuyunProperties.ImageGeneration();
        config.setBaseUrl(baseUrl);
        config.setApiKey("test-key");
        config.setDefaultSize("1024x1024");
        DashScopeImageGenerationClient client = new DashScopeImageGenerationClient(
                new AiHttpClient(), new ObjectMapper());

        ImageGenerationRequest request = new ImageGenerationRequest(config.getBaseUrl(), config.getApiKey(),
                "qwen-image-3.0", "生成一张海景图", null, config.getDefaultSize(), config.getTimeoutMs());

        byte[] image = client.generate(request);

        assertArrayEquals(new byte[]{1, 2, 3}, image);
        assertEquals("/api/v1/services/aigc/multimodal-generation/generation", path.get());
        assertEquals("Bearer test-key", authorization.get());
        assertTrue(requestBody.get().contains("\"prompt_extend\":true"));
        assertTrue(requestBody.get().contains("\"size\":\"1024*1024\""));
        assertTrue(requestBody.get().contains("\"text\":\"生成一张海景图\""));
    }
}