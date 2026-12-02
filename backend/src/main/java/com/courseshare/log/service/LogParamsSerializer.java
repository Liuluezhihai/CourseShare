package com.courseshare.log.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 日志参数脱敏器
 * 用于将controller方法的入参脱敏，防止敏感信息泄露
 */
@Component
public class LogParamsSerializer {

    // 敏感字段关键词集合，字段名包含其中任意一个就脱敏
    private static final Set<String> SENSITIVE_PARTS = Set.of(
            "password", "token", "secret", "session", "authorization"
    );
    // 序列化后字符串最大长度，防止数据库字段溢出
    private static final int MAX_LENGTH = 4000;

    // jackson序列化工具，由Spring注入
    private final ObjectMapper objectMapper;

    public LogParamsSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 对外方法：接收controller方法全部入参数组，输出脱敏后的JSON字符串
     * @param args 接口方法入参
     * @return 脱敏JSON
     */
    public String serialize(Object[] args) {
        List<Object> safe = new ArrayList<>();
        // 遍历每一个入参，做过滤、特殊处理
        for (Object argument : args) {
            // 请求、响应对象直接跳过，不序列化
            if (argument instanceof ServletRequest || argument instanceof ServletResponse) {
                continue;
            }
            // 文件上传参数，不序列化文件二进制，只保留文件元信息
            if (argument instanceof MultipartFile file) {
                Map<String, Object> metadata = new LinkedHashMap<>();
                metadata.put("fileName", file.getOriginalFilename());
                metadata.put("contentType", file.getContentType());
                metadata.put("size", file.getSize());
                safe.add(metadata);
                continue;
            }
            // 普通参数直接加入待序列化列表
            safe.add(argument);
        }
        try {
            // 转为JsonNode树，方便递归遍历脱敏
            JsonNode node = objectMapper.valueToTree(safe);
            // 递归脱敏
            mask(node);
            String json = objectMapper.writeValueAsString(node);
            // 超长截断
            return json.length() <= MAX_LENGTH ? json : json.substring(0, MAX_LENGTH);
        } catch (Exception exception) {
            // 序列化异常兜底，返回提示文本，不抛出异常
            return "[参数序列化失败]";
        }
    }

    /**
     * 递归脱敏逻辑
     * @param node json节点
     */
    private void mask(JsonNode node) {
        // 如果是对象节点，遍历所有字段
        if (node instanceof ObjectNode objectNode) {
            Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                // 字段名转小写，匹配敏感词（大小写无关）
                String key = field.getKey().toLowerCase(Locale.ROOT);
                boolean sensitive = SENSITIVE_PARTS.stream().anyMatch(key::contains);
                if (sensitive) {
                    // 敏感字段直接替换成 ***
                    objectNode.put(field.getKey(), "***");
                } else {
                    // 非敏感字段，继续递归处理子节点（支持嵌套对象）
                    mask(field.getValue());
                }
            }
        } else if (node instanceof ArrayNode arrayNode) {
            // 如果是数组，循环每个元素递归脱敏
            arrayNode.forEach(this::mask);
        }
        // 基础类型节点（字符串、数字、布尔等）不需要处理
    }
}
