package com.vibecoding.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vibecoding.config.AiConfig;
import com.vibecoding.util.JsonUtil;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
@Service
public class AiService {

    private final AiConfig aiConfig;
    private final OkHttpClient httpClient;

    public AiService(AiConfig aiConfig) {
        this.aiConfig = aiConfig;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(600, TimeUnit.SECONDS)  // 10 分钟，代码生成需要较长时间
                .writeTimeout(120, TimeUnit.SECONDS)
                .connectionPool(new ConnectionPool(5, 5, TimeUnit.MINUTES))
                .build();
    }
    
    /**
     * 读取完整的响应体内容
     */
    private String readFullResponse(Response response) throws IOException {
        if (response.body() == null) {
            return "";
        }
        // 使用 StringBuilder 读取完整响应，避免缓冲区限制
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.body().byteStream(), StandardCharsets.UTF_8))) {
            char[] buffer = new char[8192];
            int charsRead;
            while ((charsRead = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, charsRead);
            }
        }
        return sb.toString();
    }

    /**
     * 非流式调用 DeepSeek API（带限流、熔断、重试保护）
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @return AI 响应内容
     */
    @RateLimiter(name = "aiApiLimiter", fallbackMethod = "chatFallback")
    @CircuitBreaker(name = "aiApiCircuitBreaker", fallbackMethod = "chatFallback")
    @Retry(name = "aiApiRetry")
    public String chat(String systemPrompt, String userMessage) {
        String url = aiConfig.getChatCompletionUrl();

        ObjectNode requestBody = JsonUtil.getObjectMapper().createObjectNode();
        requestBody.put("model", aiConfig.getModel());

        ArrayNode messages = requestBody.putArray("messages");

        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            ObjectNode systemMsg = messages.addObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
        }

        ObjectNode userMsg = messages.addObject();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);

        // 可选参数：仅当配置了才添加
        if (aiConfig.getResponseFormat() != null) {
            ObjectNode responseFormat = requestBody.putObject("response_format");
            responseFormat.put("type", aiConfig.getResponseFormat());
        }
        if (aiConfig.getMaxTokens() != null) {
            requestBody.put("max_tokens", aiConfig.getMaxTokens());
        }

        String jsonBody = JsonUtil.toJson(requestBody);
        log.debug("AI request URL: {}", url);
        log.debug("AI request body: {}", jsonBody);

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer " + aiConfig.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "unknown error";
                log.error("AI API call failed, status: {}, body: {}", response.code(), errorBody);
                throw new RuntimeException("AI API call failed with status: " + response.code());
            }

            String responseBody = readFullResponse(response);
            log.debug("AI response length: {}", responseBody.length());

            JsonNode responseJson = JsonUtil.getObjectMapper().readTree(responseBody);
            JsonNode choices = responseJson.get("choices");
            if (choices != null && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null) {
                    return message.get("content").asText();
                }
            }

            throw new RuntimeException("Invalid AI response format");
        } catch (IOException e) {
            log.error("AI API call exception", e);
            throw new RuntimeException("AI API call exception: " + e.getMessage(), e);
        }
    }

    /**
     * 流式调用 DeepSeek API，带进度回调（带限流、熔断、重试保护）
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @param onChunk      每收到一个 chunk 时的回调
     * @param onProgress   进度回调 (0-100)
     * @return 完整响应内容
     */
    @RateLimiter(name = "aiApiLimiter", fallbackMethod = "chatStreamFallback")
    @CircuitBreaker(name = "aiApiCircuitBreaker", fallbackMethod = "chatStreamFallback")
    @Retry(name = "aiApiRetry")
    public String chatStreamWithProgress(String systemPrompt, String userMessage, 
                                         Consumer<String> onChunk, Consumer<Integer> onProgress) {
        String url = aiConfig.getChatCompletionUrl();

        ObjectNode requestBody = JsonUtil.getObjectMapper().createObjectNode();
        requestBody.put("model", aiConfig.getModel());

        ArrayNode messages = requestBody.putArray("messages");

        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            ObjectNode systemMsg = messages.addObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
        }

        ObjectNode userMsg = messages.addObject();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);

        // 可选参数
        if (aiConfig.getResponseFormat() != null) {
            ObjectNode responseFormat = requestBody.putObject("response_format");
            responseFormat.put("type", aiConfig.getResponseFormat());
        }
        if (aiConfig.getMaxTokens() != null) {
            requestBody.put("max_tokens", aiConfig.getMaxTokens());
        }

        requestBody.put("stream", true);

        String jsonBody = JsonUtil.toJson(requestBody);

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer " + aiConfig.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "unknown error";
                log.error("AI API stream call failed, status: {}, body: {}", response.code(), errorBody);
                throw new RuntimeException("AI API stream call failed with status: " + response.code());
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body().byteStream(), StandardCharsets.UTF_8));
            String line;
            StringBuilder fullContent = new StringBuilder();
            int tokenCount = 0;

            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {    // 仅处理 data chunk
                    String data = line.substring(6).trim(); // 去掉 "data: " 前缀
                    if ("[DONE]".equals(data)) {    // 检测结束标记
                        break;
                    }
                    try {
                        // 解析JSON，提取 content
                        JsonNode chunk = JsonUtil.getObjectMapper().readTree(data);
                        JsonNode choices = chunk.get("choices");
                        if (choices != null && choices.size() > 0) {
                            JsonNode delta = choices.get(0).get("delta");
                            if (delta != null && delta.has("content")) {
                                String content = delta.get("content").asText();
                                fullContent.append(content);
                                tokenCount++;
                                
                                // 每 10 个 token 更新一次进度（估算）
                                if (tokenCount % 10 == 0) {
                                    int estimatedProgress = Math.min(30 + tokenCount / 2, 95);
                                    onProgress.accept(estimatedProgress);
                                }
                                // 通知调用者收到新内容
                                onChunk.accept(content);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("Failed to parse stream chunk: {}", data);
                    }
                }
            }

            onProgress.accept(100);
            return fullContent.toString();
        } catch (IOException e) {
            log.error("AI API stream call exception", e);
            throw new RuntimeException("AI API stream call exception: " + e.getMessage(), e);
        }
    }

    /**
     * 流式调用 DeepSeek API（带限流、熔断、重试保护）
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @param onChunk      每收到一个 chunk 时的回调
     */
    @RateLimiter(name = "aiApiLimiter", fallbackMethod = "chatStreamFallback")
    @CircuitBreaker(name = "aiApiCircuitBreaker", fallbackMethod = "chatStreamFallback")
    @Retry(name = "aiApiRetry")
    public void chatStream(String systemPrompt, String userMessage, Consumer<String> onChunk) {
        String url = aiConfig.getChatCompletionUrl();

        ObjectNode requestBody = JsonUtil.getObjectMapper().createObjectNode();
        requestBody.put("model", aiConfig.getModel());

        ArrayNode messages = requestBody.putArray("messages");

        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            ObjectNode systemMsg = messages.addObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
        }

        ObjectNode userMsg = messages.addObject();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);

        // 可选参数
        if (aiConfig.getResponseFormat() != null) {
            ObjectNode responseFormat = requestBody.putObject("response_format");
            responseFormat.put("type", aiConfig.getResponseFormat());
        }
        if (aiConfig.getMaxTokens() != null) {
            requestBody.put("max_tokens", aiConfig.getMaxTokens());
        }

        requestBody.put("stream", true);

        String jsonBody = JsonUtil.toJson(requestBody);

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer " + aiConfig.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "unknown error";
                log.error("AI API stream call failed, status: {}, body: {}", response.code(), errorBody);
                throw new RuntimeException("AI API stream call failed with status: " + response.code());
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body().byteStream(), StandardCharsets.UTF_8));
            String line;
            StringBuilder fullContent = new StringBuilder();

            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String data = line.substring(6).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    try {
                        JsonNode chunk = JsonUtil.getObjectMapper().readTree(data);
                        JsonNode choices = chunk.get("choices");
                        if (choices != null && choices.size() > 0) {
                            JsonNode delta = choices.get(0).get("delta");
                            if (delta != null && delta.has("content")) {
                                String content = delta.get("content").asText();
                                fullContent.append(content);
                                onChunk.accept(content);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("Failed to parse stream chunk: {}", data);
                    }
                }
            }

            onChunk.accept(fullContent.toString());
        } catch (IOException e) {
            log.error("AI API stream call exception", e);
            throw new RuntimeException("AI API stream call exception: " + e.getMessage(), e);
        }
    }

    /**
     * 带历史消息的对话调用（带限流、熔断、重试保护）
     *
     * @param messages 消息列表（包含 role 和 content）
     * @return AI 响应内容
     */
    @RateLimiter(name = "aiApiLimiter", fallbackMethod = "chatFallback")
    @CircuitBreaker(name = "aiApiCircuitBreaker", fallbackMethod = "chatFallback")
    @Retry(name = "aiApiRetry")
    public String chatWithMessages(List<Map<String, String>> messages) {
        String url = aiConfig.getChatCompletionUrl();

        ObjectNode requestBody = JsonUtil.getObjectMapper().createObjectNode();
        requestBody.put("model", aiConfig.getModel());

        ArrayNode messagesArray = requestBody.putArray("messages");
        for (Map<String, String> msg : messages) {
            ObjectNode msgNode = messagesArray.addObject();
            msgNode.put("role", msg.get("role"));
            msgNode.put("content", msg.get("content"));
        }

        // 可选参数
        if (aiConfig.getResponseFormat() != null) {
            ObjectNode responseFormat = requestBody.putObject("response_format");
            responseFormat.put("type", aiConfig.getResponseFormat());
        }
        if (aiConfig.getMaxTokens() != null) {
            requestBody.put("max_tokens", aiConfig.getMaxTokens());
        }

        String jsonBody = JsonUtil.toJson(requestBody);

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer " + aiConfig.getApiKey())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "unknown error";
                throw new RuntimeException("AI API call failed with status: " + response.code());
            }

            String responseBody = readFullResponse(response);
            JsonNode responseJson = JsonUtil.getObjectMapper().readTree(responseBody);
            JsonNode choices = responseJson.get("choices");
            if (choices != null && choices.size() > 0) {
                return choices.get(0).get("message").get("content").asText();
            }
            throw new RuntimeException("Invalid AI response format");
        } catch (IOException e) {
            throw new RuntimeException("AI API call exception: " + e.getMessage(), e);
        }
    }

    // ============ 降级方法 ============

    /**
     * chat 方法的降级处理
     */
    public String chatFallback(String systemPrompt, String userMessage, Throwable throwable) {
        log.error("AI API call failed, triggering fallback. Reason: {}", throwable.getMessage());
        if (throwable instanceof io.github.resilience4j.ratelimiter.RequestNotPermitted) {
            throw new RuntimeException("请求过于频繁，请稍后再试（限流保护）");
        } else if (throwable instanceof io.github.resilience4j.circuitbreaker.CallNotPermittedException) {
            throw new RuntimeException("AI 服务暂时不可用，请稍后再试（熔断保护）");
        } else {
            throw new RuntimeException("AI 服务调用失败: " + throwable.getMessage());
        }
    }

    /**
     * chatStreamWithProgress 方法的降级处理
     */
    public String chatStreamFallback(String systemPrompt, String userMessage, 
                                     Consumer<String> onChunk, Consumer<Integer> onProgress, 
                                     Throwable throwable) {
        log.error("AI API stream call failed, triggering fallback. Reason: {}", throwable.getMessage());
        if (throwable instanceof io.github.resilience4j.ratelimiter.RequestNotPermitted) {
            throw new RuntimeException("请求过于频繁，请稍后再试（限流保护）");
        } else if (throwable instanceof io.github.resilience4j.circuitbreaker.CallNotPermittedException) {
            throw new RuntimeException("AI 服务暂时不可用，请稍后再试（熔断保护）");
        } else {
            throw new RuntimeException("AI 服务调用失败: " + throwable.getMessage());
        }
    }

    /**
     * chatStream 方法的降级处理
     */
    public void chatStreamFallback(String systemPrompt, String userMessage, 
                                   Consumer<String> onChunk, Throwable throwable) {
        log.error("AI API stream call failed, triggering fallback. Reason: {}", throwable.getMessage());
        if (throwable instanceof io.github.resilience4j.ratelimiter.RequestNotPermitted) {
            throw new RuntimeException("请求过于频繁，请稍后再试（限流保护）");
        } else if (throwable instanceof io.github.resilience4j.circuitbreaker.CallNotPermittedException) {
            throw new RuntimeException("AI 服务暂时不可用，请稍后再试（熔断保护）");
        } else {
            throw new RuntimeException("AI 服务调用失败: " + throwable.getMessage());
        }
    }
}