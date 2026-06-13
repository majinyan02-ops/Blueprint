package com.vibecoding.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "ai.deepseek")
public class AiConfig {

    private String apiKey;
    private String model;
    private String baseUrl;
    private String responseFormat;
    private Integer maxTokens;

    /**
     * 获取完整的聊天补全接口地址
     */
    public String getChatCompletionUrl() {
        return baseUrl + "/chat/completions";
    }
}
