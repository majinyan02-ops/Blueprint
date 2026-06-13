package com.vibecoding.service;

import com.vibecoding.model.dto.DatabaseDesign;
import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.prompt.PromptTemplate;
import com.vibecoding.util.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DatabaseDesignService {

    private final AiService aiService;
    private final PromptTemplate promptTemplate;
    private final CacheService cacheService;
    private final RequirementDiffService diffService;

    @Autowired
    public DatabaseDesignService(AiService aiService, PromptTemplate promptTemplate,
                                  CacheService cacheService, RequirementDiffService diffService) {
        this.aiService = aiService;
        this.promptTemplate = promptTemplate;
        this.cacheService = cacheService;
        this.diffService = diffService;
    }

    /**
     * 根据解析后的需求生成数据库设计（带缓存）
     *
     * @param parsedRequirement 解析后的需求
     * @return 数据库设计
     */
    public DatabaseDesign design(ParsedRequirement parsedRequirement) {
        String requirementJson = JsonUtil.toJson(parsedRequirement);
        String fingerprint = diffService.fingerprint(requirementJson);

        // 1. MD5 精确匹配
        DatabaseDesign cached = cacheService.get(fingerprint, "DATABASE", DatabaseDesign.class);
        if (cached != null) {
            log.info("Database design cache HIT (exact match) for system: {}", parsedRequirement.getSystemName());
            return cached;
        }

        // 2. SimHash 近似匹配
        DatabaseDesign similarCached = cacheService.findBySimilarity(requirementJson, "DATABASE", DatabaseDesign.class);
        if (similarCached != null) {
            log.info("Database design cache HIT (SimHash approximate match) for system: {}", parsedRequirement.getSystemName());
            return similarCached;
        }

        // 3. 未命中，调用 AI
        log.info("Starting database design for system: {}", parsedRequirement.getSystemName());

        String systemPrompt = promptTemplate.getTemplate("database-designer");
        String userMessage = JsonUtil.toJson(parsedRequirement);

        String aiResponse = aiService.chat(systemPrompt, userMessage);
        log.debug("AI response for database design: {}", aiResponse);

        String jsonStr = extractJson(aiResponse);
        DatabaseDesign result = JsonUtil.fromJson(jsonStr, DatabaseDesign.class);
        if (result == null) {
            throw new RuntimeException("Failed to parse AI response into DatabaseDesign");
        }

        // 写入缓存（带 SimHash 索引）
        cacheService.put(fingerprint, "DATABASE", result, requirementJson);

        log.info("Database design completed, tables: {}",
                result.getTables() != null ? result.getTables().size() : 0);

        return result;
    }

    /**
     * 从 AI 响应中提取 JSON 字符串
     */
    private String extractJson(String response) {
        int jsonBlockStart = response.indexOf("```json");
        if (jsonBlockStart >= 0) {
            int contentStart = response.indexOf("\n", jsonBlockStart) + 1;
            int contentEnd = response.indexOf("```", contentStart);
            if (contentEnd > contentStart) {
                return response.substring(contentStart, contentEnd).trim();
            }
        }

        int codeBlockStart = response.indexOf("```");
        if (codeBlockStart >= 0) {
            int contentStart = response.indexOf("\n", codeBlockStart) + 1;
            int contentEnd = response.indexOf("```", contentStart);
            if (contentEnd > contentStart) {
                return response.substring(contentStart, contentEnd).trim();
            }
        }

        return response.trim();
    }
}
