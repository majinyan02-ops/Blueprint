package com.vibecoding.controller;

import com.vibecoding.model.vo.Result;
import com.vibecoding.model.vo.TaskStatus;
import com.vibecoding.service.AsyncTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/task")
public class TaskController {

    @Autowired
    private AsyncTaskService asyncTaskService;

    /**
     * 查询任务状态
     */
    @GetMapping("/{taskId}")
    public Result<TaskStatus> getTaskStatus(@PathVariable String taskId) {
        log.info("Querying task status for taskId: {}", taskId);
        TaskStatus status = asyncTaskService.getTaskStatus(taskId);
        return Result.success(status);
    }
}
