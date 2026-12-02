package com.courseshare.recommendation.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Qdrant向量数据库HTTP客户端
 * 封装Qdrant REST API，实现集合自动创建、向量写入、删除、相似检索、回查向量能力
 */
@Component
public class QdrantClient {

    /**
     * 检索结果记录：资源id + 相似度分数
     */
    public record QdrantCandidate(Long resourceId, double score) {
    }

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;
    private final String apiKey;
    private final String collection;
    private final boolean enabled;
    private final int dimensions;
    private final Duration requestTimeout;
    // 集合操作锁，防止多线程并发创建/重建集合
    private final Object collectionLock = new Object();

    public QdrantClient(
            ObjectMapper objectMapper,
            @Value("${qdrant.enabled:true}") boolean enabled,
            @Value("${qdrant.url:http://localhost:6333}") String baseUrl,
            @Value("${qdrant.api-key:}") String apiKey,
            @Value("${qdrant.collection:courseshare_resources}") String collection,
            @Value("${ai.embedding-dimensions:0}") int dimensions,
            @Value("${qdrant.connect-timeout-ms:3000}") long connectTimeoutMs,
            @Value("${qdrant.request-timeout-ms:10000}") long requestTimeoutMs) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.baseUrl = normalize(baseUrl);
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.collection = collection == null || collection.isBlank()
                ? "courseshare_resources"
                : collection.trim();
        this.dimensions = dimensions;
        this.requestTimeout = Duration.ofMillis(Math.max(1000, requestTimeoutMs));
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(500, connectTimeoutMs)))
                .build();
    }

    /**
     * 判断客户端是否有效开启并配置完成
     */
    public boolean configured() {
        return enabled && !baseUrl.isBlank() && dimensions > 0;
    }

    public String collection() {
        return collection;
    }

    /**
     * 保证集合一定存在；维度不匹配时自动删旧集合重建
     */
    public void ensureCollection() {
        if (!configured()) {
            throw new IllegalStateException("Qdrant 未配置");
        }
        synchronized (collectionLock) {
            HttpResult current = request("GET", collectionPath(), null);
            // 404：集合不存在，新建
            if (current.status() == 404) {
                createCollection();
                return;
            }
            requireSuccess(current, "读取 Qdrant Collection");
            // 读取已存在集合的向量维度
            JsonNode vectors = current.body().path("result").path("config").path("params").path("vectors");
            int actualDimensions = vectors.isNumber()
                    ? vectors.asInt()
                    : vectors.path("size").asInt(0);
            // 维度不一致，删除重建，保证和Embedding模型维度对齐
            if (actualDimensions != dimensions) {
                HttpResult delete = request("DELETE", collectionPath(), null);
                requireSuccess(delete, "重建 Qdrant Collection");
                createCollection();
            }
        }
    }

    /**
     * 强制删除并重新创建集合
     */
    public void recreateCollection() {
        if (!configured()) {
            throw new IllegalStateException("Qdrant 未配置");
        }
        synchronized (collectionLock) {
            HttpResult delete = request("DELETE", collectionPath(), null);
            if (delete.status() != 404) {
                requireSuccess(delete, "删除 Qdrant Collection");
            }
            createCollection();
        }
    }

    /**
     * 写入/更新单条向量点（upsert，存在则覆盖，不存在则新增）
     * wait=true：同步等待写入完成再返回
     * @param resourceId 业务资源主键
     * @param vector 向量数组
     * @param payload 附加元数据
     */
    public void upsert(Long resourceId, double[] vector, Map<String, Object> payload) {
        ensureCollection();
        Map<String, Object> body = Map.of(
                "points", List.of(Map.of(
                        "id", resourceId,
                        "vector", vector,
                        "payload", payload
                ))
        );
        HttpResult result = request(
                "PUT",
                collectionPath() + "/points?wait=true",
                body
        );
        requireSuccess(result, "写入 Qdrant 向量");
    }

    /**
     * 根据资源id删除向量点
     */
    public void delete(Long resourceId) {
        if (!configured()) {
            return;
        }
        HttpResult result = request(
                "POST",
                collectionPath() + "/points/delete?wait=true",
                Map.of("points", List.of(resourceId))
        );
        if (result.status() != 404) {
            requireSuccess(result, "删除 Qdrant 向量");
        }
    }

    /**
     * 向量相似度检索，返回topN相似候选
     * with_payload=false：不返回payload，节省带宽
     * @param vector 查询向量
     * @param limit 返回数量
     * @return 候选列表（id+分数）
     */
    public List<QdrantCandidate> search(double[] vector, int limit) {
        if (!configured()) {
            throw new IllegalStateException("Qdrant 未配置");
        }
        HttpResult result = request(
                "POST",
                collectionPath() + "/points/search",
                Map.of(
                        "vector", vector,
                        "limit", limit,
                        "with_payload", false
                )
        );
        requireSuccess(result, "查询 Qdrant 相似向量");
        List<QdrantCandidate> candidates = new ArrayList<>();
        for (JsonNode point : result.body().path("result")) {
            try {
                candidates.add(new QdrantCandidate(
                        Long.parseLong(point.path("id").asText()),
                        point.path("score").asDouble()
                ));
            } catch (NumberFormatException ignored) {
                // Only numeric resource IDs are produced by this application.
            }
        }
        return candidates;
    }

    /**
     * 批量回查：根据一批resourceId，拿到对应的向量
     */
    public Map<Long, double[]> vectors(Collection<Long> resourceIds) {
        if (!configured() || resourceIds.isEmpty()) {
            return Map.of();
        }
        HttpResult result = request(
                "POST",
                collectionPath() + "/points",
                Map.of(
                        "ids", resourceIds,
                        "with_vector", true,
                        "with_payload", false
                )
        );
        requireSuccess(result, "读取 Qdrant 资源向量");
        Map<Long, double[]> vectors = new LinkedHashMap<>();
        for (JsonNode point : result.body().path("result")) {
            try {
                Long id = Long.parseLong(point.path("id").asText());
                JsonNode vector = point.path("vector");
                if (vector.isArray() && vector.size() == dimensions) {
                    double[] values = new double[dimensions];
                    for (int index = 0; index < dimensions; index++) {
                        values[index] = vector.get(index).asDouble();
                    }
                    vectors.put(id, values);
                }
            } catch (NumberFormatException ignored) {
                // Ignore non-numeric point IDs.
            }
        }
        return vectors;
    }

    /**
     * 创建集合：向量维度 + 余弦相似度距离
     */
    private void createCollection() {
        HttpResult result = request(
                "PUT",
                collectionPath(),
                Map.of("vectors", Map.of(
                        "size", dimensions,
                        "distance", "Cosine"
                ))
        );
        requireSuccess(result, "创建 Qdrant Collection");
    }

    /**
     * 底层HTTP请求封装，统一构造请求头、序列化、收发
     */
    private HttpResult request(String method, String path, Object body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(requestTimeout)
                    .header("Content-Type", "application/json");
            // Qdrant 的鉴权头是 api-key，不是 Bearer
            if (!apiKey.isBlank()) {
                builder.header("api-key", apiKey);
            }
            String json = body == null ? "" : objectMapper.writeValueAsString(body);
            builder.method(method, json.isEmpty()
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(json));
            HttpResponse<String> response = httpClient.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            JsonNode parsed = response.body() == null || response.body().isBlank()
                    ? objectMapper.createObjectNode()
                    : objectMapper.readTree(response.body());
            return new HttpResult(response.statusCode(), parsed);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Qdrant 请求被中断", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("Qdrant 请求失败: " + exception.getMessage(), exception);
        }
    }

    /**
     * 状态码校验，非2xx抛异常，附带Qdrant返回的错误信息
     */
    private void requireSuccess(HttpResult result, String action) {
        if (result.status() < 200 || result.status() >= 300) {
            String detail = result.body().path("status").path("error").asText("");
            throw new IllegalStateException(action + "失败，HTTP " + result.status()
                    + (detail.isBlank() ? "" : "，" + detail));
        }
    }

    /**
     * 集合接口路径，对集合名做URL编码，防止特殊字符
     */
    private String collectionPath() {
        return "/collections/" + URLEncoder.encode(collection, StandardCharsets.UTF_8);
    }

    /**
     * 标准化baseUrl，去除末尾多余斜杠，避免双斜杠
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

    /**
     * HTTP返回结果封装：状态码 + JsonNode解析后的响应体
     */
    private record HttpResult(int status, JsonNode body) {
    }
}
