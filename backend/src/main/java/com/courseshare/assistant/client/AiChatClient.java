package com.courseshare.assistant.client;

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
 * AI大模型对话客户端
 * 封装兼容OpenAI接口规范的对话请求，支持配置地址、密钥、模型，同步调用获取回答
 */
@Component
public class AiChatClient {

    /**
     * 对话消息记录内部记录类
     * @param role 消息角色：system / user / assistant
     * @param content 消息文本内容
     */
    public record ChatMessage(String role, String content) {
    }

    // Jackson序列化工具，用于Java对象和JSON互转
    private final ObjectMapper objectMapper;
    // JDK11内置HTTP客户端，发起HTTP请求
    private final HttpClient httpClient;
    // AI服务基础地址，例如 http://localhost:8000/v1
    private final String baseUrl;
    // API鉴权密钥
    private final String apiKey;
    // 模型名称，例如 gpt-3.5-turbo
    private final String model;
    // 单次请求整体超时时间
    private final Duration requestTimeout;

    /**
     * 构造方法，由Spring注入配置
     * @param objectMapper jackson序列化实例
     * @param baseUrl 配置文件 ai.chat.base-url
     * @param apiKey 配置文件 ai.chat.api-key
     * @param model 配置文件 ai.chat.model
     * @param connectTimeoutMs 连接超时毫秒数 ai.chat.connect-timeout-ms，默认5000
     * @param requestTimeoutMs 请求总超时毫秒数 ai.chat.request-timeout-ms，默认30000
     */
    public AiChatClient(
            ObjectMapper objectMapper,
            @Value("${ai.chat.base-url:}") String baseUrl,
            @Value("${ai.chat.api-key:}") String apiKey,
            @Value("${ai.chat.model:}") String model,
            @Value("${ai.chat.connect-timeout-ms:5000}") long connectTimeoutMs,
            @Value("${ai.chat.request-timeout-ms:30000}") long requestTimeoutMs) {
        this.objectMapper = objectMapper;
        this.baseUrl = normalize(baseUrl);
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null ? "" : model.trim();
        // 请求超时最小限制3秒，防止配置过小导致频繁报错
        this.requestTimeout = Duration.ofMillis(Math.max(3000, requestTimeoutMs));
        // 构建JDK HttpClient，设置连接超时，最小1秒
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(1000, connectTimeoutMs)))
                .build();
    }

    /**
     * 判断当前客户端是否已经完成必要配置
     * @return true=配置齐全，可以发起对话；false=缺少地址或模型
     */
    public boolean configured() {
        return !baseUrl.isBlank() && !model.isBlank();
    }

    /**
     * 同步对话接口，传入消息列表，返回AI回答文本
     * @param messages 对话上下文消息列表
     * @return AI返回的文本内容
     * @throws IllegalStateException 未配置、HTTP异常、返回内容非法等情况抛出
     */
    public String chat(List<ChatMessage> messages) {
        // 前置校验：未配置直接抛异常
        if (!configured()) {
            throw new IllegalStateException("AI 聊天服务未配置");
        }
        try {
            // 组装请求体，遵循OpenAI chat/completions协议格式
            String requestBody = objectMapper.writeValueAsString(Map.of(
                    "model", model,
                    "messages", messages,
                    "temperature", 0.3, // 温度，越低回答越稳定、确定性强
                    "max_tokens", 2000, // 最大输出token上限
                    "stream", false     // 关闭流式输出，一次性返回完整结果
            ));
            // 构造HTTP请求
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(requestTimeout) // 单次请求总超时
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody));
            // 如果配置了apiKey，追加Bearer鉴权头
            if (!apiKey.isBlank()) {
                builder.header("Authorization", "Bearer " + apiKey);
            }
            // 发送请求，接收字符串响应
            HttpResponse<String> response = httpClient.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            // HTTP状态码非2xx，抛出异常
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("AI 聊天服务返回 HTTP " + response.statusCode());
            }
            // 解析JSON，提取 choices[0].message.content
            JsonNode content = objectMapper.readTree(response.body())
                    .path("choices").path(0).path("message").path("content");
            // 校验返回内容是否是有效文本
            if (!content.isTextual() || content.asText().isBlank()) {
                throw new IllegalStateException("AI 聊天服务未返回有效内容");
            }
            // 返回去除首尾空白的回答
            return content.asText().trim();
        } catch (InterruptedException exception) {
            // 线程被中断，恢复中断标记，向上抛出业务异常
            Thread.currentThread().interrupt();
            throw new IllegalStateException("AI 聊天请求被中断", exception);
        } catch (Exception exception) {
            // 如果本身就是非法状态异常，直接抛出；其余异常包装为统一异常
            if (exception instanceof IllegalStateException stateException) {
                throw stateException;
            }
            throw new IllegalStateException("AI 聊天请求失败: " + exception.getMessage(), exception);
        }
    }

    /**
     * 标准化baseUrl，去除末尾多余的斜杠，避免拼接地址出现 //
     * @param value 原始url字符串
     * @return 清理后的地址
     */
    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        // 循环删除末尾所有 "/"
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
