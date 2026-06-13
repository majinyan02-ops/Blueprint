package com.vibecoding.service;

import com.vibecoding.model.dto.DatabaseDesign;
import com.vibecoding.model.dto.ErDiagramData;
import com.vibecoding.prompt.PromptTemplate;
import com.vibecoding.util.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ErDiagramService {

    private final AiService aiService;
    private final PromptTemplate promptTemplate;

    public ErDiagramService(AiService aiService, PromptTemplate promptTemplate) {
        this.aiService = aiService;
        this.promptTemplate = promptTemplate;
    }

    /**
     * 根据数据库设计生成 ER 图数据
     *
     * @param databaseDesign 数据库设计
     * @return ER 图数据（nodes + edges）
     */
    public ErDiagramData generate(DatabaseDesign databaseDesign) {
        log.info("Starting ER diagram data generation, tables: {}",
                databaseDesign.getTables() != null ? databaseDesign.getTables().size() : 0);

        String systemPrompt = promptTemplate.getTemplate("er-diagram-data");
        String userMessage = JsonUtil.toJson(databaseDesign);

        String aiResponse = aiService.chat(systemPrompt, userMessage);
        log.debug("AI response for ER diagram: {}", aiResponse);

        String jsonStr = JsonUtil.extractJson(aiResponse);
        ErDiagramData result = JsonUtil.fromJson(jsonStr, ErDiagramData.class);
        if (result == null) {
            throw new RuntimeException("Failed to parse AI response into ErDiagramData");
        }

        log.info("ER diagram data generated, nodes: {}, edges: {}",
                result.getNodes() != null ? result.getNodes().size() : 0,
                result.getEdges() != null ? result.getEdges().size() : 0);

        return result;
    }
}
