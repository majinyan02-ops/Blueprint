package com.vibecoding.service;

import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.model.dto.RequirementInput;
import com.vibecoding.prompt.PromptTemplate;
import com.vibecoding.util.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class RequirementParseService {

    private final AiService aiService;
    private final PromptTemplate promptTemplate;

    public RequirementParseService(AiService aiService, PromptTemplate promptTemplate) {
        this.aiService = aiService;
        this.promptTemplate = promptTemplate;
    }

    /**
     * 解析用户需求
     *
     * @param input 需求输入
     * @return 解析后的需求结构
     */
    public ParsedRequirement parse(RequirementInput input) {
        log.info("Starting requirement parsing for content length: {}", input.getContent().length());

        String systemPrompt = promptTemplate.getTemplate("requirement-parser");
        String userMessage = input.getContent();

        // 如果用户提供了系统名称提示，附加到用户消息中
        if (input.getSystemNameHint() != null && !input.getSystemNameHint().isEmpty()) {
            userMessage = userMessage + "\n\n提示：系统名称参考: " + input.getSystemNameHint();
        }

        String aiResponse = aiService.chat(systemPrompt, userMessage);
        log.debug("AI response for requirement parsing: {}", aiResponse);

        // 尝试提取 JSON 部分（AI 可能会在 JSON 外包裹 markdown 代码块）
        String jsonStr = JsonUtil.extractJson(aiResponse);

        ParsedRequirement result = JsonUtil.fromJson(jsonStr, ParsedRequirement.class);
        if (result == null) {
            throw new RuntimeException("Failed to parse AI response into ParsedRequirement");
        }

        // 补全缺失的系统名称
        if (result.getSystemName() == null || result.getSystemName().isEmpty()) {
            result.setSystemName("未命名系统");
        }

        log.info("Requirement parsed successfully, system: {}, modules: {}",
                result.getSystemName(),
                result.getModules() != null ? result.getModules().size() : 0);

        return result;
    }

    /**
     * 从文件内容解析需求
     *
     * @param fileContent 文件内容
     * @return 解析后的需求结构
     */
    public ParsedRequirement parseFromFileContent(String fileContent) {
        RequirementInput input = new RequirementInput();
        input.setContent(fileContent);
        return parse(input);
    }
}
