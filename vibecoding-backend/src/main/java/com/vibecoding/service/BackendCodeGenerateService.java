package com.vibecoding.service;

import com.vibecoding.model.dto.DatabaseDesign;
import com.vibecoding.model.dto.GeneratedCode;
import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.prompt.PromptTemplate;
import com.vibecoding.util.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class BackendCodeGenerateService {

    private final AiService aiService;
    private final PromptTemplate promptTemplate;

    public BackendCodeGenerateService(AiService aiService, PromptTemplate promptTemplate) {
        this.aiService = aiService;
        this.promptTemplate = promptTemplate;
    }

    /**
     * 根据需求和数据库设计生成后端代码
     *
     * @param parsedRequirement 解析后的需求
     * @param databaseDesign    数据库设计
     * @return 生成的代码
     */
    public GeneratedCode generate(ParsedRequirement parsedRequirement, DatabaseDesign databaseDesign) {
        log.info("Starting backend code generation for system: {}", parsedRequirement.getSystemName());

        String systemPrompt = promptTemplate.getTemplate("backend-code-generator");

        Map<String, String> variables = new HashMap<>();
        variables.put("parsedRequirement", JsonUtil.toJson(parsedRequirement));
        variables.put("databaseDesign", JsonUtil.toJson(databaseDesign));
        variables.put("systemName", parsedRequirement.getSystemName());

        String renderedPrompt = promptTemplate.render("backend-code-generator", variables);

        // 组合用户消息：将需求和数据库设计一起发送
        Map<String, Object> userPayload = new HashMap<>();
        userPayload.put("parsedRequirement", parsedRequirement);
        userPayload.put("databaseDesign", databaseDesign);
        String userMessage = JsonUtil.toJson(userPayload);

        String aiResponse = aiService.chat(systemPrompt, userMessage);
        log.debug("AI response for backend code generation (length: {})", aiResponse.length());

        String jsonStr = JsonUtil.extractJson(aiResponse);
        GeneratedCode result = JsonUtil.fromJson(jsonStr, GeneratedCode.class);
        if (result == null) {
            throw new RuntimeException("Failed to parse AI response into GeneratedCode");
        }

        log.info("Backend code generation completed, files: {}",
                result.getFiles() != null ? result.getFiles().size() : 0);

        return result;
    }

    /**
     * 生成前端代码
     *
     * @param parsedRequirement 解析后的需求
     * @param databaseDesign    数据库设计
     * @return 生成的代码
     */
    public GeneratedCode generateFrontend(ParsedRequirement parsedRequirement, DatabaseDesign databaseDesign) {
        log.info("Starting frontend code generation for system: {}", parsedRequirement.getSystemName());

        String systemPrompt = promptTemplate.getTemplate("frontend-code-generator");

        Map<String, Object> userPayload = new HashMap<>();
        userPayload.put("parsedRequirement", parsedRequirement);
        userPayload.put("databaseDesign", databaseDesign);
        String userMessage = JsonUtil.toJson(userPayload);

        String aiResponse = aiService.chat(systemPrompt, userMessage);
        log.info("AI response for frontend code generation (length: {})", aiResponse.length());
        log.info("AI response first 1000 chars: {}", 
                aiResponse.length() > 1000 ? aiResponse.substring(0, 1000) + "..." : aiResponse);

        String jsonStr = JsonUtil.extractJson(aiResponse);
        log.info("Extracted JSON (first 500 chars): {}", 
                jsonStr.length() > 500 ? jsonStr.substring(0, 500) + "..." : jsonStr);
        
        GeneratedCode result = JsonUtil.fromJson(jsonStr, GeneratedCode.class);
        if (result == null) {
            log.error("Failed to parse JSON to GeneratedCode. JSON length: {}", jsonStr.length());
            throw new RuntimeException("Failed to parse AI response into GeneratedCode");
        }

        log.info("Frontend code generation completed, files: {}",
                result.getFiles() != null ? result.getFiles().size() : 0);

        return result;
    }
}
