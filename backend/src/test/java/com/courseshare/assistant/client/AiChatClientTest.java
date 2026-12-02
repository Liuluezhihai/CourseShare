package com.courseshare.assistant.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AiChatClientTest {

    @Test
    void parsesOpenAiCompatibleChatResponse() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] response = "{\"choices\":[{\"message\":{\"content\":\"这是回答\"}}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            AiChatClient client = new AiChatClient(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/v1",
                    "test-key",
                    "test-model",
                    1000,
                    5000
            );

            assertEquals("这是回答", client.chat(List.of(
                    new AiChatClient.ChatMessage("user", "测试")
            )));
        } finally {
            server.stop(0);
        }
    }
}
