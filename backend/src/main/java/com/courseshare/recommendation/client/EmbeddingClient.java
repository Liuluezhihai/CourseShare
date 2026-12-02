package com.courseshare.recommendation.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Embedding向量模型远程调用客户端
 * 调用外部向量服务接口，把文本转为向量数组，用于向量检索、推荐模块
 */
@Component
public class EmbeddingClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int dimensions;
    private final Duration requestTimeout;

    public EmbeddingClient(
            ObjectMapper objectMapper,
            @Value("${ai.base-url:}") String baseUrl,
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.embedding-model:}") String model,
            @Value("${ai.embedding-dimensions:0}") int dimensions,
            @Value("${ai.connect-timeout-ms:3000}") long connectTimeoutMs,
            @Value("${ai.request-timeout-ms:15000}") long requestTimeoutMs) {
        this.objectMapper = objectMapper;
        // 底层json序列化工具
        this.baseUrl = normalize(baseUrl);
        // 向量服务地址，自动处理末尾斜杠
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        // 鉴权key，Bearer方式放在header
        this.model = model == null ? "" : model.trim();
        // 向量模型名称
        this.dimensions = dimensions;
        // 向量维度，例如BGE-M3可以是1024
        this.requestTimeout = Duration.ofMillis(Math.max(1000, requestTimeoutMs));
        // 请求整体超时，保底至少1000ms
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(500, connectTimeoutMs)))
                .build();
        // jdk原生HttpClient，连接超时保底500ms
    }

    /**
     * 判断客户端是否完成有效配置
     */
    public boolean configured() {
        return !baseUrl.isBlank() && !model.isBlank() && dimensions > 0;
    }

    /**
     * 获取当前使用的embedding模型名
     */
    public String model() {
        return model;
    }

    /**
     * 获取向量维度
     */
    public int dimensions() {
        return dimensions;
    }

    /**
     * 核心方法：输入一段文本，返回double[]向量
     * @param text 待向量化文本
     * @return 向量数组
     */
    public double[] embed(String text) {
        if (!configured()) {
            throw new IllegalStateException("Embeddings 服务未配置");
        }
        try {
            // 构造请求体，符合openai兼容格式 /embeddings
            String body = objectMapper.writeValueAsString(Map.of(
                    "model", model,
                    "input", text
            ));
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/embeddings"))
                    .timeout(requestTimeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
            // 有apiKey才添加Authorization头
            if (!apiKey.isBlank()) {
                builder.header("Authorization", "Bearer " + apiKey);
            }
            HttpResponse<String> response = httpClient.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            // 非2xx状态码直接抛异常
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Embeddings 服务返回 HTTP " + response.statusCode());
            }
            // 解析json路径：data[0].embedding
            JsonNode vector = objectMapper.readTree(response.body()).path("data").path(0).path("embedding");
            // 强校验返回向量维度，防止模型配置和数据库索引不一致
            if (!vector.isArray() || vector.size() != dimensions) {
                throw new IllegalStateException(
                        "Embeddings 维度不匹配，期望 " + dimensions + "，实际 " + vector.size()
                );
            }
            // JsonNode转原生double数组
            double[] result = new double[dimensions];
            for (int index = 0; index < dimensions; index++) {
                result[index] = vector.get(index).asDouble();
            }
            return result;
        } catch (InterruptedException exception) {
            // 线程中断：恢复中断标记再抛出
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Embeddings 请求被中断", exception);
        } catch (Exception exception) {
            // 原样抛出已有的IllegalStateException，其余异常包装
            if (exception instanceof IllegalStateException stateException) {
                throw stateException;
            }
            throw new IllegalStateException("Embeddings 请求失败: " + exception.getMessage(), exception);
        }
    }

    /**
     * 标准化baseUrl：去除末尾多余的/，避免拼接成 http://xxx//embeddings
     */
    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
