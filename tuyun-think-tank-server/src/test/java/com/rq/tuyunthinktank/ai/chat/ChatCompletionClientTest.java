package com.rq.tuyunthinktank.ai.chat;

import com.rq.tuyunthinktank.ai.http.AiHttpClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatCompletionClientTest {

    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<String> path = new AtomicReference<>();
    private String responseBody = """
            {"choices":[{"message":{"content":"最终回答","tool_calls":[{"id":"call_1","function":{"name":"search_pictures","arguments":"{\\"mode\\":\\"keyword\\"}"}}]},"finish_reason":"tool_calls"}],"usage":{"prompt_tokens":12,"completion_tokens":7}}
            """;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void completeParsesMessageUsageAndToolCalls() {
        ChatCompletionClient client = client();

        ChatCompletionResponse response = client.complete(
                baseUrl + "/v1", "test-key", "{\"model\":\"test\"}", 5000);

        assertEquals("/v1/chat/completions", path.get());
        assertEquals("最终回答", response.content());
        assertEquals("tool_calls", response.finishReason());
        assertEquals(12, response.promptTokens());
        assertEquals(7, response.completionTokens());
        assertEquals("search_pictures", response.toolCalls().get(0).name());
        assertEquals("{\"mode\":\"keyword\"}", response.toolCalls().get(0).arguments());
    }

    @Test
    void completeAcceptsFullEndpointWithoutDuplicatingPath() {
        ChatCompletionClient client = client();

        client.complete(baseUrl + "/v1/chat/completions", "test-key", "{}", 5000);

        assertEquals("/v1/chat/completions", path.get());
    }

    @Test
    void missingChoicesKeepsStableReason() {
        responseBody = "{\"usage\":{}}";
        ChatCompletionClient client = client();

        ChatCompletionException error = assertThrows(ChatCompletionException.class,
                () -> client.complete(baseUrl + "/v1", "test-key", "{}", 5000));

        assertTrue(error.getReason() == ChatCompletionException.Reason.NO_CHOICES);
    }

    private ChatCompletionClient client() {
        return new ChatCompletionClient(new AiHttpClient(), new ObjectMapper());
    }
}