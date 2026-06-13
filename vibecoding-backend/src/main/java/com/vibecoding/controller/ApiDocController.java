package com.vibecoding.controller;

import com.vibecoding.model.dto.ApiDocument;
import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.model.vo.Result;
import com.vibecoding.service.ApiDocGenerateService;
import com.vibecoding.service.AsyncTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/apidoc")
public class ApiDocController {

    @Autowired
    private ApiDocGenerateService apiDocGenerateService;

    @Autowired
    private AsyncTaskService asyncTaskService;

    /**
     * 生成接口文档（同步）
     */
    @PostMapping("/generate")
    public Result<ApiDocument> generate(@RequestBody ParsedRequirement parsedRequirement) {
        log.info("Received API doc generation request for system: {}", parsedRequirement.getSystemName());
        try {
            ApiDocument result = apiDocGenerateService.generate(parsedRequirement);
            return Result.success(result);
        } catch (Exception e) {
            log.error("API doc generation failed", e);
            return Result.error("接口文档生成失败: " + e.getMessage());
        }
    }

    /**
     * 异步生成接口文档
     */
    @PostMapping("/generate/async")
    public Result<String> generateAsync(@RequestBody ParsedRequirement parsedRequirement) {
        log.info("Received async API doc generation request for system: {}", parsedRequirement.getSystemName());
        try {
            // 1. 创建任务并立即返回 taskId
            String taskId = asyncTaskService.createTask("APIDOC");
            // 2. 启动异步执行（不等待）
            asyncTaskService.generateApiDocAsync(taskId, parsedRequirement);
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("Async API doc generation submit failed", e);
            return Result.error("提交异步任务失败: " + e.getMessage());
        }
    }

    /**
     * 生成 OpenAPI 3.0 格式接口文档（同步）
     */
    @PostMapping("/generate/openapi")
    public Result<String> generateOpenApi(@RequestBody ParsedRequirement parsedRequirement) {
        log.info("Received OpenAPI 3.0 generation request for system: {}", parsedRequirement.getSystemName());
        try {
            String result = apiDocGenerateService.generateOpenApi(parsedRequirement);
            return Result.success(result);
        } catch (Exception e) {
            log.error("OpenAPI 3.0 generation failed", e);
            return Result.error("OpenAPI 文档生成失败: " + e.getMessage());
        }
    }

    /**
     * 异步生成 OpenAPI 3.0 格式接口文档
     */
    @PostMapping("/generate/openapi/async")
    public Result<String> generateOpenApiAsync(@RequestBody ParsedRequirement parsedRequirement) {
        log.info("Received async OpenAPI 3.0 generation request for system: {}", parsedRequirement.getSystemName());
        try {
            String taskId = asyncTaskService.createTask("OPENAPI");
            asyncTaskService.generateOpenApiDocAsync(taskId, parsedRequirement);
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("Async OpenAPI 3.0 generation submit failed", e);
            return Result.error("提交异步任务失败: " + e.getMessage());
        }
    }
}
