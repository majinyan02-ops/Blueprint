package com.vibecoding.service;

import com.vibecoding.model.dto.DatabaseDesign;
import com.vibecoding.model.dto.ParsedRequirement;
import com.vibecoding.model.vo.TaskStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class AsyncTaskService {

    private final Map<String, TaskStatus> taskMap = new ConcurrentHashMap<>();

    @Autowired
    private RequirementParseService requirementParseService;

    @Autowired
    private DatabaseDesignService databaseDesignService;

    @Autowired
    private ApiDocGenerateService apiDocGenerateService;

    @Autowired
    private ErDiagramService erDiagramService;

    @Autowired
    private BackendCodeGenerateService backendCodeGenerateService;

    /**
     * 创建任务并立即返回 taskId（不等待执行）
     */
    public String createTask(String type) {
        String taskId = generateTaskId();
        TaskStatus status = new TaskStatus(taskId, type);
        status.setStatus("PENDING");
        status.setProgress(0);
        status.setMessage("任务等待执行...");
        taskMap.put(taskId, status);
        return taskId;
    }

    /**
     * 异步解析需求
     */
    @Async("taskExecutor")
    public void parseRequirementAsync(String taskId, String content) {
        CompletableFuture<Void> progressTask = null;
        try {
            updateTaskRunning(taskId, 10, "正在解析需求...");
            updateTaskRunning(taskId, 30, "正在调用 AI 分析需求...");
            progressTask = startProgressSimulation(taskId, 30, 80, 2000);

            com.vibecoding.model.dto.RequirementInput input = new com.vibecoding.model.dto.RequirementInput();
            input.setContent(content);
            ParsedRequirement result = requirementParseService.parse(input);

            completeTask(taskId, result, "需求解析完成");
        } catch (Exception e) {
            failTask(taskId, "需求解析失败", e);
        } finally {
            cancelProgressTask(progressTask);
        }
    }

    /**
     * 异步生成数据库设计
     */
    @Async("taskExecutor")
    public void generateDatabaseAsync(String taskId, ParsedRequirement parsedRequirement) {
        CompletableFuture<Void> progressTask = null;
        try {
            updateTaskRunning(taskId, 10, "正在设计数据库...");
            updateTaskRunning(taskId, 30, "正在调用 AI 生成表结构...");
            progressTask = startProgressSimulation(taskId, 30, 80, 2000);

            DatabaseDesign result = databaseDesignService.design(parsedRequirement);

            completeTask(taskId, result, "数据库设计完成");
        } catch (Exception e) {
            failTask(taskId, "数据库设计失败", e);
        } finally {
            cancelProgressTask(progressTask);
        }
    }

    /**
     * 异步生成 API 文档
     */
    @Async("taskExecutor")
    public void generateApiDocAsync(String taskId, ParsedRequirement parsedRequirement) {
        CompletableFuture<Void> progressTask = null;
        try {
            updateTaskRunning(taskId, 10, "正在生成 API 文档...");
            updateTaskRunning(taskId, 30, "正在调用 AI 生成接口文档...");
            progressTask = startProgressSimulation(taskId, 30, 80, 2000);

            var result = apiDocGenerateService.generate(parsedRequirement);

            completeTask(taskId, result, "API 文档生成完成");
        } catch (Exception e) {
            failTask(taskId, "API 文档生成失败", e);
        } finally {
            cancelProgressTask(progressTask);
        }
    }

    /**
     * 异步生成 OpenAPI 3.0 文档（使用流式调用，真实进度）
     */
    @Async("taskExecutor")
    public void generateOpenApiDocAsync(String taskId, ParsedRequirement parsedRequirement) {
        try {
            updateTaskRunning(taskId, 10, "正在生成 OpenAPI 3.0 文档...");
            updateTaskRunning(taskId, 30, "正在调用 AI 生成标准接口文档...");

            var result = apiDocGenerateService.generateOpenApiStream(parsedRequirement, progress -> {
                // 根据 AI 实际生成进度更新
                updateTaskProgress(taskId, progress);
            });

            completeTask(taskId, result, "OpenAPI 3.0 文档生成完成");
        } catch (Exception e) {
            failTask(taskId, "OpenAPI 3.0 文档生成失败", e);
        }
    }

    /**
     * 异步生成 ER 图数据
     */
    @Async("taskExecutor")
    public void generateErDiagramAsync(String taskId, DatabaseDesign databaseDesign) {
        CompletableFuture<Void> progressTask = null;
        try {
            updateTaskRunning(taskId, 10, "正在生成 ER 图数据...");
            updateTaskRunning(taskId, 30, "正在调用 AI 生成节点和边...");
            progressTask = startProgressSimulation(taskId, 30, 80, 2000);

            var result = erDiagramService.generate(databaseDesign);

            completeTask(taskId, result, "ER 图数据生成完成");
        } catch (Exception e) {
            failTask(taskId, "ER 图数据生成失败", e);
        } finally {
            cancelProgressTask(progressTask);
        }
    }

    /**
     * 异步生成后端代码
     */
    @Async("taskExecutor")
    public void generateBackendCodeAsync(String taskId, ParsedRequirement parsedRequirement, DatabaseDesign databaseDesign) {
        CompletableFuture<Void> progressTask = null;
        try {
            updateTaskRunning(taskId, 10, "正在生成后端代码...");
            updateTaskRunning(taskId, 20, "正在调用 AI 生成实体类...");
            progressTask = startProgressSimulation(taskId, 20, 80, 2000);

            var result = backendCodeGenerateService.generate(parsedRequirement, databaseDesign);

            completeTask(taskId, result, "后端代码生成完成");
        } catch (Exception e) {
            failTask(taskId, "后端代码生成失败", e);
        } finally {
            cancelProgressTask(progressTask);
        }
    }

    /**
     * 异步生成前端代码
     */
    @Async("taskExecutor")
    public void generateFrontendCodeAsync(String taskId, ParsedRequirement parsedRequirement, DatabaseDesign databaseDesign) {
        CompletableFuture<Void> progressTask = null;
        try {
            updateTaskRunning(taskId, 10, "正在生成前端代码...");
            updateTaskRunning(taskId, 20, "正在调用 AI 生成 Vue 组件...");
            progressTask = startProgressSimulation(taskId, 20, 80, 2000);

            var result = backendCodeGenerateService.generateFrontend(parsedRequirement, databaseDesign);

            completeTask(taskId, result, "前端代码生成完成");
        } catch (Exception e) {
            failTask(taskId, "前端代码生成失败", e);
        } finally {
            cancelProgressTask(progressTask);
        }
    }

    /**
     * 查询任务状态
     */
    public TaskStatus getTaskStatus(String taskId) {
        TaskStatus status = taskMap.get(taskId);
        if (status == null) {
            TaskStatus notFound = new TaskStatus();
            notFound.setTaskId(taskId);
            notFound.setStatus("NOT_FOUND");
            notFound.setMessage("任务不存在");
            return notFound;
        }
        return status;
    }

    // ============ 私有辅助方法 ============

    /**
     * 启动进度模拟，让前端看到进度在增长
     */
    private CompletableFuture<Void> startProgressSimulation(String taskId, int startProgress, int endProgress, long intervalMs) {
        return CompletableFuture.runAsync(() -> {
            int currentProgress = startProgress;
            while (currentProgress < endProgress) {
                try {
                    TimeUnit.MILLISECONDS.sleep(intervalMs);
                    currentProgress += 5;
                    if (currentProgress > endProgress) {
                        currentProgress = endProgress;
                    }
                    updateTaskProgress(taskId, currentProgress);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    /**
     * 安全取消进度任务
     */
    private void cancelProgressTask(CompletableFuture<Void> progressTask) {
        if (progressTask != null && !progressTask.isDone()) {
            progressTask.cancel(true);
        }
    }

    private void updateTaskProgress(String taskId, int progress) {
        TaskStatus status = taskMap.get(taskId);
        if (status != null && "RUNNING".equals(status.getStatus())) {
            status.setProgress(progress);
        }
    }

    private void updateTaskRunning(String taskId, int progress, String message) {
        TaskStatus status = taskMap.get(taskId);
        if (status != null) {
            status.setStatus("RUNNING");
            status.setProgress(progress);
            status.setMessage(message);
        }
    }

    private void completeTask(String taskId, Object result, String message) {
        TaskStatus status = taskMap.get(taskId);
        if (status != null) {
            status.setStatus("COMPLETED");
            status.setProgress(100);
            status.setMessage(message);
            status.setResult(result);
            status.setCompleteTime(System.currentTimeMillis());
        }
    }

    private void failTask(String taskId, String message, Exception e) {
        log.error("Async task failed: {}", taskId, e);
        TaskStatus status = taskMap.get(taskId);
        if (status != null) {
            status.setStatus("FAILED");
            status.setProgress(0);
            status.setMessage(message + ": " + e.getMessage());
            status.setError(e.getMessage());
            status.setCompleteTime(System.currentTimeMillis());
        }
    }

    private String generateTaskId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
