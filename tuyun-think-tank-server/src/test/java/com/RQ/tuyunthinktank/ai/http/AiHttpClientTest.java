package com.RQ.tuyunthinktank.ai.http;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiHttpClientTest {

    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> contentType = new AtomicReference<>();
    private final AtomicReference<String> body = new AtomicReference<>();
    private int status = 200;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/echo", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.createContext("/image", exchange -> {
            byte[] response = new byte[]{1, 2, 3};
            exchange.sendResponseHeaders(status, response.length);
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
    void postJsonSendsAuthenticationAndPreservesBody() {
        AiHttpClient client = new AiHttpClient();

        String response = client.postJson(baseUrl + "/echo", "test-key",
                "{\"message\":\"中文\"}", 5000, Map.of("X-Test", "1"));

        assertEquals("{\"ok\":true}", response);
        assertEquals("Bearer test-key", authorization.get());
        assertEquals("application/json", contentType.get());
        assertEquals("{\"message\":\"中文\"}", body.get());
    }

    @Test
    void nonSuccessStatusIsReported() {
        status = 429;
        AiHttpClient client = new AiHttpClient();

        AiHttpException error = assertThrows(AiHttpException.class,
                () -> client.postJson(baseUrl + "/echo", "test-key", "{}", 5000));

        assertEquals(429, error.getStatusCode());
    }

    @Test
    void getBytesReturnsDownloadedContent() {
        AiHttpClient client = new AiHttpClient();

        assertArrayEquals(new byte[]{1, 2, 3}, client.getBytes(baseUrl + "/image", 5000));
    }
}