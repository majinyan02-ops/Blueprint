package com.vibecoding.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RequirementInput {

    @NotBlank(message = "需求内容不能为空")
    private String content;

    /**
     * 可选的系统名称提示
     */
    private String systemNameHint;
}
