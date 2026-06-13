package com.vibecoding.controller;

import com.vibecoding.model.dto.DatabaseDesign;
import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.model.vo.Result;
import com.vibecoding.service.AsyncTaskService;
import com.vibecoding.service.DatabaseDesignService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/database")
public class DatabaseController {

    @Autowired
    private DatabaseDesignService databaseDesignService;

    @Autowired
    private AsyncTaskService asyncTaskService;

    /**
     * 生成数据库设计（同步）
     */
    @PostMapping("/design")
    public Result<DatabaseDesign> design(@RequestBody ParsedRequirement parsedRequirement) {
        log.info("Received database design request for system: {}", parsedRequirement.getSystemName());
        try {
            DatabaseDesign result = databaseDesignService.design(parsedRequirement);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Database design failed", e);
            return Result.error("数据库设计失败: " + e.getMessage());
        }
    }

    /**
     * 异步生成数据库设计
     */
    @PostMapping("/design/async")
    public Result<String> designAsync(@RequestBody ParsedRequirement parsedRequirement) {
        log.info("Received async database design request for system: {}", parsedRequirement.getSystemName());
        try {
            String taskId = asyncTaskService.createTask("DATABASE");
            asyncTaskService.generateDatabaseAsync(taskId, parsedRequirement);
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("Async database design submit failed", e);
            return Result.error("提交异步任务失败: " + e.getMessage());
        }
    }
}
