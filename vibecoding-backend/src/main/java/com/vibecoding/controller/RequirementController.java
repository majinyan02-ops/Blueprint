package com.vibecoding.controller;

import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.model.dto.RequirementInput;
import com.vibecoding.model.vo.Result;
import com.vibecoding.model.vo.TaskStatus;
import com.vibecoding.service.AsyncTaskService;
import com.vibecoding.service.RequirementParseService;
import com.vibecoding.util.FileUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/requirement")
public class RequirementController {

    @Autowired
    private RequirementParseService requirementParseService;

    @Autowired
    private AsyncTaskService asyncTaskService;

    /**
     * 解析需求（同步）
     */
    @PostMapping("/parse")
    public Result<ParsedRequirement> parse(@Valid @RequestBody RequirementInput input) {
        log.info("Received requirement parse request, content length: {}", input.getContent().length());
        try {
            ParsedRequirement result = requirementParseService.parse(input);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Requirement parse failed", e);
            return Result.error("需求解析失败: " + e.getMessage());
        }
    }

    /**
     * 上传文件解析需求（同步）
     */
    @PostMapping("/upload")
    public Result<ParsedRequirement> upload(@RequestParam("file") MultipartFile file) {
        log.info("Received file upload for requirement parsing, file: {}", file.getOriginalFilename());

        // 校验文件类型
        List<String> allowedExtensions = List.of("txt", "md", "json", "doc", "docx", "pdf");
        String fileName = file.getOriginalFilename();
        if (fileName == null || !FileUtil.isAllowedExtension(fileName, allowedExtensions)) {
            return Result.error("不支持的文件类型，仅支持: txt, md, json, doc, docx, pdf");
        }

        try {
            String content = FileUtil.readUploadedFileContent(file.getBytes(), fileName);
            ParsedRequirement result = requirementParseService.parseFromFileContent(content);
            return Result.success(result);
        } catch (Exception e) {
            log.error("File upload requirement parse failed", e);
            return Result.error("文件解析失败: " + e.getMessage());
        }
    }

    /**
     * 异步解析需求
     */
    @PostMapping("/parse/async")
    public Result<String> parseAsync(@Valid @RequestBody RequirementInput input) {
        log.info("Received async requirement parse request");
        try {
            String taskId = asyncTaskService.createTask("PARSE");
            asyncTaskService.parseRequirementAsync(taskId, input.getContent());
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("Async requirement parse submit failed", e);
            return Result.error("提交异步任务失败: " + e.getMessage());
        }
    }
}
