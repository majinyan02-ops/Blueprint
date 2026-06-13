package com.vibecoding.controller;

import com.vibecoding.model.dto.DatabaseDesign;
import com.vibecoding.model.dto.ErDiagramData;
import com.vibecoding.model.vo.Result;
import com.vibecoding.service.AsyncTaskService;
import com.vibecoding.service.ErDiagramService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/erdiagram")
public class ErDiagramController {

    @Autowired
    private ErDiagramService erDiagramService;

    @Autowired
    private AsyncTaskService asyncTaskService;

    /**
     * 生成 ER 图数据（同步）
     */
    @PostMapping("/generate")
    public Result<ErDiagramData> generate(@RequestBody DatabaseDesign databaseDesign) {
        log.info("Received ER diagram generation request, tables: {}",
                databaseDesign.getTables() != null ? databaseDesign.getTables().size() : 0);
        try {
            ErDiagramData result = erDiagramService.generate(databaseDesign);
            return Result.success(result);
        } catch (Exception e) {
            log.error("ER diagram generation failed", e);
            return Result.error("ER图数据生成失败: " + e.getMessage());
        }
    }

    /**
     * 异步生成 ER 图数据
     */
    @PostMapping("/generate/async")
    public Result<String> generateAsync(@RequestBody DatabaseDesign databaseDesign) {
        log.info("Received async ER diagram generation request");
        try {
            String taskId = asyncTaskService.createTask("ERDIAGRAM");
            asyncTaskService.generateErDiagramAsync(taskId, databaseDesign);
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("Async ER diagram generation submit failed", e);
            return Result.error("提交异步任务失败: " + e.getMessage());
        }
    }
}
