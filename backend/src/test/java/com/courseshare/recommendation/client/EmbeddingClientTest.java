package com.courseshare.recommendation.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EmbeddingClientTest {

    @Test
    void parsesOpenAiCompatibleEmbeddingResponse() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/embeddings", exchange -> {
            byte[] response = "{\"data\":[{\"embedding\":[0.1,0.2,0.3]}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            EmbeddingClient client = new EmbeddingClient(
                    new ObjectMapper(),
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/v1",
                    "test-key",
                    "test-model",
                    3,
                    1000,
                    3000
            );

            assertArrayEquals(
                    new double[]{0.1, 0.2, 0.3},
                    client.embed("course text"),
                    0.000001
            );
            assertEquals(3, client.dimensions());
        } finally {
            server.stop(0);
        }
    }
}
