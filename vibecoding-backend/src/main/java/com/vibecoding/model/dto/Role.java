package com.vibecoding.model.dto;

import lombok.Data;
import java.util.List;

/**
 * 用户角色信息
 */
@Data
public class Role {

    /**
     * 角色名称，例如: 老师、学生、管理员
     */
    private String name;

    /**
     * 角色描述，例如: 负责教学活动的用户
     */
    private String description;

    /**
     * 角色权限与功能列表
     */
    private List<String> permissions;
}
