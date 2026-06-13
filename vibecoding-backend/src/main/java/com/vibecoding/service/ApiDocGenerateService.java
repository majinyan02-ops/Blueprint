package com.vibecoding.service;

import com.vibecoding.model.dto.ApiDocument;
import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.prompt.PromptTemplate;
import com.vibecoding.service.RequirementDiffService.ModuleDiff;
import com.vibecoding.util.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class ApiDocGenerateService {

    private final AiService aiService;
    private final PromptTemplate promptTemplate;
    private final CacheService cacheService;
    private final RequirementDiffService diffService;

    @Autowired
    public ApiDocGenerateService(AiService aiService, PromptTemplate promptTemplate,
                                  CacheService cacheService, RequirementDiffService diffService) {
        this.aiService = aiService;
        this.promptTemplate = promptTemplate;
        this.cacheService = cacheService;
        this.diffService = diffService;
    }

    /**
     * 根据解析后的需求生成 API 文档（带缓存 + 增量更新）
     *
     * @param parsedRequirement 解析后的需求
     * @return API 文档
     */
    public ApiDocument generate(ParsedRequirement parsedRequirement) {
        // 1. 检查完整缓存（MD5 精确匹配）
        String requirementJson = JsonUtil.toJson(parsedRequirement);
        String fingerprint = diffService.fingerprint(requirementJson);
        ApiDocument cached = cacheService.get(fingerprint, "APIDOC", ApiDocument.class);
        if (cached != null) {
            log.info("API doc cache HIT (exact match) for system: {}", parsedRequirement.getSystemName());
            return cached;
        }

        // 2. SimHash 近似匹配（相似需求复用缓存）
        ApiDocument similarCached = cacheService.findBySimilarity(requirementJson, "APIDOC", ApiDocument.class);
        if (similarCached != null) {
            log.info("API doc cache HIT (SimHash approximate match) for system: {}", parsedRequirement.getSystemName());
            return similarCached;
        }

        // 3. 未命中，进行增量更新或全量生成
        ApiDocument result = generateWithIncrementalUpdate(parsedRequirement, fingerprint);

        // 4. 写入缓存（带 SimHash 索引）
        cacheService.put(fingerprint, "APIDOC", result, requirementJson);

        return result;
    }

    /**
     * 根据解析后的需求生成 OpenAPI 3.0 格式文档（带缓存）
     *
     * @param parsedRequirement 解析后的需求
     * @return OpenAPI 3.0 JSON 字符串
     */
    public String generateOpenApi(ParsedRequirement parsedRequirement) {
        String fingerprint = diffService.fingerprint(JsonUtil.toJson(parsedRequirement));

        // 检查缓存
        String cached = cacheService.get(fingerprint, "OPENAPI", String.class);
        if (cached != null) {
            log.info("OpenAPI doc cache hit for system: {}", parsedRequirement.getSystemName());
            return cached;
        }

        log.info("Starting OpenAPI 3.0 doc generation for system: {}", parsedRequirement.getSystemName());

        String systemPrompt = promptTemplate.getTemplate("api-doc-generator-openapi");
        String userMessage = JsonUtil.toJson(parsedRequirement);

        String aiResponse = aiService.chat(systemPrompt, userMessage);
        log.debug("AI response for OpenAPI generation: {}", aiResponse);

        String jsonStr = extractJson(aiResponse);
        if (jsonStr == null || jsonStr.isEmpty()) {
            throw new RuntimeException("Failed to generate OpenAPI document");
        }

        // 写入缓存
        cacheService.put(fingerprint, "OPENAPI", jsonStr);

        log.info("OpenAPI 3.0 doc generation completed");
        return jsonStr;
    }

    /**
     * 根据解析后的需求生成 OpenAPI 3.0 格式文档（流式，带缓存 + 进度回调）
     *
     * @param parsedRequirement 解析后的需求
     * @param onProgress        进度回调
     * @return OpenAPI 3.0 JSON 字符串
     */
    public String generateOpenApiStream(ParsedRequirement parsedRequirement, java.util.function.Consumer<Integer> onProgress) {
        String fingerprint = diffService.fingerprint(JsonUtil.toJson(parsedRequirement));

        // 检查缓存
        String cached = cacheService.get(fingerprint, "OPENAPI", String.class);
        if (cached != null) {
            log.info("OpenAPI doc cache hit (stream) for system: {}", parsedRequirement.getSystemName());
            onProgress.accept(100);
            return cached;
        }

        log.info("Starting OpenAPI 3.0 stream generation for system: {}", parsedRequirement.getSystemName());

        String systemPrompt = promptTemplate.getTemplate("api-doc-generator-openapi");
        String userMessage = JsonUtil.toJson(parsedRequirement);

        StringBuilder fullResponse = new StringBuilder();
        
        String aiResponse = aiService.chatStreamWithProgress(
            systemPrompt, 
            userMessage,
            chunk -> fullResponse.append(chunk),
            progress -> {
                onProgress.accept(progress);
                log.debug("OpenAPI generation progress: {}%", progress);
            }
        );

        log.debug("AI stream response for OpenAPI generation: {}", aiResponse);

        String jsonStr = extractJson(aiResponse);
        if (jsonStr == null || jsonStr.isEmpty()) {
            throw new RuntimeException("Failed to generate OpenAPI document");
        }

        // 写入缓存
        cacheService.put(fingerprint, "OPENAPI", jsonStr);

        log.info("OpenAPI 3.0 stream generation completed");
        return jsonStr;
    }

    // ============ 增量更新逻辑 ============

    /**
     * 增量更新：只对变化的模块调用 AI，未变化的模块从缓存读取
     */
    private ApiDocument generateWithIncrementalUpdate(ParsedRequirement parsedRequirement, String fingerprint) {
        log.info("Starting incremental API doc generation for system: {}", parsedRequirement.getSystemName());

        // 尝试从最近的缓存中找到旧结果进行 diff
        ApiDocument oldResult = findNearestCache(fingerprint);
        
        if (oldResult == null || oldResult.getModules() == null || oldResult.getModules().isEmpty()) {
            // 没有旧缓存，全量生成
            log.info("No previous cache found, doing full generation");
            return generateFull(parsedRequirement);
        }

        // 分析模块差异
        ModuleDiff diff = diffService.diffModules(
                buildOldParsedRequirement(oldResult),
                parsedRequirement
        );

        if (!diff.isHasChanges()) {
            // 没有变化，直接返回旧结果
            log.info("No changes detected, returning cached result");
            return oldResult;
        }

        if (diff.isAllNew()) {
            // 全部是新增模块，全量生成
            log.info("All modules are new, doing full generation");
            return generateFull(parsedRequirement);
        }

        // 增量生成：只重新生成变化的部分
        log.info("Incremental generation: {} modules changed, {} unchanged",
                diff.getModifiedModules().size() + diff.getAddedModules().size(),
                diff.getUnchangedModules().size());

        // 对变化的模块调用 AI
        ParsedRequirement changedReq = buildChangedRequirement(parsedRequirement, diff);
        ApiDocument changedResult = generateFull(changedReq);

        // 合并结果
        ApiDocument mergedResult = mergeResults(oldResult, changedResult, diff);

        log.info("Incremental API doc generation completed");
        return mergedResult;
    }

    /**
     * 全量生成（无缓存）
     */
    private ApiDocument generateFull(ParsedRequirement parsedRequirement) {
        return generateWithTemplate(parsedRequirement, "api-doc-generator");
    }

    /**
     * 从缓存中找到最近的旧结果
     */
    private ApiDocument findNearestCache(String fingerprint) {
        // 遍历内存缓存，找到最近的 APIDOC 缓存
        // 简化实现：直接返回 null，让系统做全量生成
        // 后续可以扩展为 LRU 缓存查找
        return null;
    }

    /**
     * 从旧的 ApiDocument 反推 ParsedRequirement（用于 diff）
     */
    private ParsedRequirement buildOldParsedRequirement(ApiDocument oldDoc) {
        ParsedRequirement req = new ParsedRequirement();
        // 简化实现：无法完整反推，返回 null 让系统做全量生成
        return null;
    }

    /**
     * 构建只包含变化模块的需求
     */
    private ParsedRequirement buildChangedRequirement(ParsedRequirement fullReq, ModuleDiff diff) {
        ParsedRequirement changed = new ParsedRequirement();
        changed.setSystemName(fullReq.getSystemName());
        changed.setDescription(fullReq.getDescription());
        changed.setRoles(fullReq.getRoles());

        List<ParsedRequirement.Module> changedModules = new ArrayList<>();
        for (var module : fullReq.getModules()) {
            if (diff.getAddedModules().contains(module.getName())
                    || diff.getModifiedModules().contains(module.getName())) {
                changedModules.add(module);
            }
        }
        changed.setModules(changedModules);
        return changed;
    }

    /**
     * 合并旧结果和新生成的结果
     */
    private ApiDocument mergeResults(ApiDocument oldResult, ApiDocument changedResult, ModuleDiff diff) {
        ApiDocument merged = new ApiDocument();

        List<ApiDocument.ApiModule> allModules = new ArrayList<>();

        // 保留未变化的模块
        if (oldResult.getModules() != null) {
            for (var module : oldResult.getModules()) {
                if (diff.getUnchangedModules().contains(module.getName())) {
                    allModules.add(module);
                }
            }
        }

        // 添加新生成的模块
        if (changedResult.getModules() != null) {
            allModules.addAll(changedResult.getModules());
        }

        merged.setModules(allModules);
        return merged;
    }

    /**
     * 使用指定模板生成 API 文档
     */
    private ApiDocument generateWithTemplate(ParsedRequirement parsedRequirement, String templateName) {
        String systemPrompt = promptTemplate.getTemplate(templateName);
        String userMessage = JsonUtil.toJson(parsedRequirement);

        String aiResponse = aiService.chat(systemPrompt, userMessage);

        String jsonStr = extractJson(aiResponse);
        
        try {
            ApiDocument result = JsonUtil.fromJson(jsonStr, ApiDocument.class);
            if (result == null) {
                log.error("[Parse Error] AI response length: {}, JSON length: {}", aiResponse.length(), jsonStr.length());
                log.error("[Parse Error] First 300 chars of extracted JSON: {}", 
                        jsonStr.length() > 300 ? jsonStr.substring(0, 300) + "..." : jsonStr);
                throw new RuntimeException("Failed to parse AI response into ApiDocument");
            }
            
            if (result.getModules() == null || result.getModules().isEmpty()) {
                log.error("[Empty Error] Modules is null or empty");
                throw new RuntimeException("AI response contains empty modules");
            }

            log.info("API doc generation completed, modules: {}", result.getModules().size());
            return result;
        } catch (Exception e) {
            log.error("[Parse Error] Exception: {}", e.getMessage());
            log.error("[Parse Error] First 200 chars of AI response: {}", 
                    aiResponse.length() > 200 ? aiResponse.substring(0, 200) + "..." : aiResponse);
            log.error("[Parse Error] First 200 chars of extracted JSON: {}", 
                    jsonStr.length() > 200 ? jsonStr.substring(0, 200) + "..." : jsonStr);
            throw new RuntimeException("Failed to parse AI response into ApiDocument: " + e.getMessage());
        }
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