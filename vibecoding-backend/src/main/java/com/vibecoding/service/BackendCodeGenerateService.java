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

        String jsonStr = extractJson(aiResponse);
        GeneratedCode result = JsonUtil.fromJson(jsonStr, GeneratedCode.class);
        if (result == null) {
            throw new RuntimeException("Failed to parse AI response into GeneratedCode");
        }

        log.info("Backend code generation completed, files: {}",
                result.getFiles() != null ? result.getFiles().size() : 0);

        return result;
    }

    /**
     * 生成前端代码（预留接口）
     *
     * @param parsedRequirement 解析后的需求
     * @param databaseDesign    数据库设计
     * @return 生成的代码
     */
    public GeneratedCode generateFrontend(ParsedRequirement parsedRequirement, DatabaseDesign databaseDesign) {
        log.info("Starting frontend code generation for system: {}", parsedRequirement.getSystemName());

        String systemPrompt = "你是一个专业的前端开发工程师，请根据用户需求和数据库设计生成完整的前端项目代码。" +
                "技术栈：Vue 3 + TypeScript + Element Plus + Pinia + Vue Router。" +
                "请以 JSON 格式返回，包含 projectType、techStack、files（数组，每个文件包含 path、name、content、type、description）、description、runInstructions 字段。";

        Map<String, Object> userPayload = new HashMap<>();
        userPayload.put("parsedRequirement", parsedRequirement);
        userPayload.put("databaseDesign", databaseDesign);
        String userMessage = JsonUtil.toJson(userPayload);

        String aiResponse = aiService.chat(systemPrompt, userMessage);

        String jsonStr = extractJson(aiResponse);
        GeneratedCode result = JsonUtil.fromJson(jsonStr, GeneratedCode.class);
        if (result == null) {
            throw new RuntimeException("Failed to parse AI response into GeneratedCode");
        }

        log.info("Frontend code generation completed, files: {}",
                result.getFiles() != null ? result.getFiles().size() : 0);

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
