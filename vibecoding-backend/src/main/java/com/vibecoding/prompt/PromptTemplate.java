package com.vibecoding.prompt;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class PromptTemplate {

    private final Map<String, String> templateCache = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        loadTemplates();
    }

    /**
     * 加载所有 Prompt 模板文件
     */
    private void loadTemplates() {
        String[] templateNames = {
                "requirement-parser",
                "database-designer",
                "api-doc-generator",
                "api-doc-generator-openapi",
                "er-diagram-data",
                "backend-code-generator",
                "frontend-code-generator"
        };
        for (String name : templateNames) {
            try {
                String content = loadTemplateFile(name + ".txt");
                if (content != null && !content.isEmpty()) {
                    templateCache.put(name, content);
                    log.info("Loaded prompt template: {}", name);
                }
            } catch (Exception e) {
                log.warn("Failed to load prompt template: {}", name, e);
            }
        }
    }

    /**
     * 从 classpath 加载模板文件
     */
    private String loadTemplateFile(String fileName) throws IOException {
        ClassPathResource resource = new ClassPathResource("prompts/" + fileName);
        try (InputStream is = resource.getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 获取指定名称的 Prompt 模板
     *
     * @param templateName 模板名称
     * @return 模板内容
     */
    public String getTemplate(String templateName) {
        String template = templateCache.get(templateName);
        if (template == null) {
            log.warn("Prompt template not found: {}", templateName);
            return "";
        }
        return template;
    }

    /**
     * 获取模板并进行变量替换
     *
     * @param templateName 模板名称
     * @param variables    变量映射
     * @return 替换后的内容
     */
    public String render(String templateName, Map<String, String> variables) {
        String template = getTemplate(templateName);
        if (template == null || template.isEmpty()) {
            return "";
        }
        String result = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return result;
    }

    /**
     * 重新加载所有模板
     */
    public void reload() {
        templateCache.clear();
        loadTemplates();
        log.info("All prompt templates reloaded");
    }
}
