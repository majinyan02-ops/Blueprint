package com.vibecoding.model.vo;

import lombok.Data;

@Data
public class TaskStatus {

    /**
     * 任务 ID
     */
    private String taskId;

    /**
     * 任务类型: PARSE, DATABASE, APIDOC, ERDIAGRAM, CODEGEN
     */
    private String type;

    /**
     * 任务状态: PENDING, RUNNING, COMPLETED, FAILED
     */
    private String status;

    /**
     * 进度百分比 0-100
     */
    private int progress;

    /**
     * 状态描述信息
     */
    private String message;

    /**
     * 任务结果（完成后填充）
     */
    private Object result;

    /**
     * 错误信息（失败时填充）
     */
    private String error;

    /**
     * 创建时间戳
     */
    private long createTime;

    /**
     * 完成时间戳
     */
    private long completeTime;

    public TaskStatus() {
        this.createTime = System.currentTimeMillis();
        this.status = "PENDING";
        this.progress = 0;
    }

    public TaskStatus(String taskId, String type) {
        this();
        this.taskId = taskId;
        this.type = type;
    }
}
