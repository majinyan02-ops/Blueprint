package com.vibecoding.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class JsonUtil {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    static {
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        objectMapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        objectMapper.configure(SerializationFeature.INDENT_OUTPUT, true);
    }

    private JsonUtil() {
    }

    /**
     * 对象转 JSON 字符串
     */
    public static String toJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize object to JSON", e);
            return null;
        }
    }

    /**
     * 对象转格式化的 JSON 字符串
     */
    public static String toPrettyJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize object to pretty JSON", e);
            return null;
        }
    }

    /**
     * JSON 字符串转对象
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize JSON to {}", clazz.getSimpleName(), e);
            return null;
        }
    }

    /**
     * JSON 字符串转复杂类型对象
     */
    public static <T> T fromJson(String json, TypeReference<T> typeRef) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize JSON to type", e);
            return null;
        }
    }

    /**
     * 获取 ObjectMapper 实例
     */
    public static ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    /**
     * 从 AI 响应中提取 JSON 字符串
     * 处理 markdown 代码块包裹、注释前缀、纯文本等情况
     *
     * @param response AI 响应内容
     * @return 提取的 JSON 字符串
     * @throws RuntimeException 如果无法找到 JSON
     */
    public static String extractJson(String response) {
        if (response == null || response.isBlank()) {
            throw new RuntimeException("AI response is empty");
        }

        // 1. 尝试提取 ```json ... ``` 中的内容
        int jsonBlockStart = response.indexOf("```json");
        if (jsonBlockStart >= 0) {
            int contentStart = response.indexOf("\n", jsonBlockStart) + 1;
            int contentEnd = response.indexOf("```", contentStart);
            if (contentEnd > contentStart) {
                String json = response.substring(contentStart, contentEnd).trim();
                log.debug("Extracted JSON from ```json block");
                return json;
            }
        }

        // 2. 尝试提取 ``` ... ``` 中的内容（需以 { 开头）
        int codeBlockStart = response.indexOf("```");
        if (codeBlockStart >= 0) {
            int contentStart = response.indexOf("\n", codeBlockStart) + 1;
            int contentEnd = response.indexOf("```", contentStart);
            if (contentEnd > contentStart) {
                String content = response.substring(contentStart, contentEnd).trim();
                if (content.startsWith("{")) {
                    log.debug("Extracted JSON from ``` block");
                    return content;
                }
            }
        }

        // 3. 找第一个 { 的位置（跳过注释行），并尝试找到完整的 JSON 对象
        int firstBrace = -1;
        String[] lines = response.split("\n");
        int charOffset = 0;
        for (String line : lines) {
            String trimmed = line.trim();
            // 跳过空行、注释行
            if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("#") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
                charOffset += line.length() + 1;
                continue;
            }
            int braceIndex = trimmed.indexOf('{');
            if (braceIndex >= 0) {
                firstBrace = charOffset + braceIndex;
                break;
            }
            charOffset += line.length() + 1;
        }

        if (firstBrace >= 0) {
            // 使用括号匹配找到完整的 JSON 对象
            String json = extractBalancedJson(response, firstBrace);
            if (json != null) {
                log.debug("Extracted balanced JSON from position {}", firstBrace);
                return json;
            }
        }

        // 4. 没有找到 JSON，抛出异常
        log.error("No JSON found in AI response, first 500 chars: {}",
                response.substring(0, Math.min(500, response.length())));
        throw new RuntimeException("AI response does not contain valid JSON. Response starts with: " +
                response.substring(0, Math.min(100, response.length())));
    }

    /**
     * 从指定位置提取完整的 JSON 对象（通过括号匹配）
     */
    private static String extractBalancedJson(String text, int startIndex) {
        if (startIndex < 0 || startIndex >= text.length() || text.charAt(startIndex) != '{') {
            return null;
        }

        int depth = 0;
        boolean inString = false;
        boolean escape = false;

        for (int i = startIndex; i < text.length(); i++) {
            char c = text.charAt(i);

            if (escape) {
                escape = false;
                continue;
            }

            if (c == '\\' && inString) {
                escape = true;
                continue;
            }

            if (c == '"') {
                inString = !inString;
                continue;
            }

            if (inString) {
                continue;
            }

            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return text.substring(startIndex, i + 1);
                }
            }
        }

        // 括号不匹配，返回从 { 到末尾的内容
        log.warn("Unbalanced JSON braces, returning partial content");
        return text.substring(startIndex);
    }
}
