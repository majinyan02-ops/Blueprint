package com.vibecoding.controller;

import com.vibecoding.model.dto.DatabaseDesign;
import com.vibecoding.model.dto.GeneratedCode;
import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.model.vo.Result;
import com.vibecoding.service.AsyncTaskService;
import com.vibecoding.service.BackendCodeGenerateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/codegen")
public class CodeGenController {

    @Autowired
    private BackendCodeGenerateService backendCodeGenerateService;

    @Autowired
    private AsyncTaskService asyncTaskService;

    /**
     * 生成后端代码（同步）
     */
    @PostMapping("/backend")
    public Result<GeneratedCode> generateBackend(@RequestBody Map<String, Object> request) {
        log.info("Received backend code generation request");

        try {
            ParsedRequirement parsedRequirement = parseParsedRequirement(request);
            DatabaseDesign databaseDesign = parseDatabaseDesign(request);

            GeneratedCode result = backendCodeGenerateService.generate(parsedRequirement, databaseDesign);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Backend code generation failed", e);
            return Result.error("后端代码生成失败: " + e.getMessage());
        }
    }

    /**
     * 生成前端代码（同步）
     */
    @PostMapping("/frontend")
    public Result<GeneratedCode> generateFrontend(@RequestBody Map<String, Object> request) {
        log.info("Received frontend code generation request");

        try {
            ParsedRequirement parsedRequirement = parseParsedRequirement(request);
            DatabaseDesign databaseDesign = parseDatabaseDesign(request);

            GeneratedCode result = backendCodeGenerateService.generateFrontend(parsedRequirement, databaseDesign);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Frontend code generation failed", e);
            return Result.error("前端代码生成失败: " + e.getMessage());
        }
    }

    /**
     * 异步生成后端代码
     */
    @PostMapping("/backend/async")
    public Result<String> generateBackendAsync(@RequestBody Map<String, Object> request) {
        log.info("Received async backend code generation request");

        try {
            ParsedRequirement parsedRequirement = parseParsedRequirement(request);
            DatabaseDesign databaseDesign = parseDatabaseDesign(request);

            String taskId = asyncTaskService.createTask("CODEGEN");
            asyncTaskService.generateBackendCodeAsync(taskId, parsedRequirement, databaseDesign);
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("Async backend code generation submit failed", e);
            return Result.error("提交异步任务失败: " + e.getMessage());
        }
    }

    /**
     * 异步生成前端代码
     */
    @PostMapping("/frontend/async")
    public Result<String> generateFrontendAsync(@RequestBody Map<String, Object> request) {
        log.info("Received async frontend code generation request");

        try {
            ParsedRequirement parsedRequirement = parseParsedRequirement(request);
            DatabaseDesign databaseDesign = parseDatabaseDesign(request);

            String taskId = asyncTaskService.createTask("CODEGEN_FRONTEND");
            asyncTaskService.generateFrontendCodeAsync(taskId, parsedRequirement, databaseDesign);
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("Async frontend code generation submit failed", e);
            return Result.error("提交异步任务失败: " + e.getMessage());
        }
    }

    /**
     * 从请求中解析 ParsedRequirement
     */
    @SuppressWarnings("unchecked")
    private ParsedRequirement parseParsedRequirement(Map<String, Object> request) {
        Object req = request.get("parsedRequirement");
        if (req == null) {
            throw new RuntimeException("parsedRequirement is required");
        }
        return com.vibecoding.util.JsonUtil.fromJson(
                com.vibecoding.util.JsonUtil.toJson(req), ParsedRequirement.class);
    }

    /**
     * 从请求中解析 DatabaseDesign
     */
    @SuppressWarnings("unchecked")
    private DatabaseDesign parseDatabaseDesign(Map<String, Object> request) {
        Object db = request.get("databaseDesign");
        if (db == null) {
            throw new RuntimeException("databaseDesign is required");
        }
        return com.vibecoding.util.JsonUtil.fromJson(
                com.vibecoding.util.JsonUtil.toJson(db), DatabaseDesign.class);
    }
}
