package com.vibecoding.model.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ParsedRequirement {

    /**
     * 系统名称
     */
    private String systemName;

    /**
     * 系统描述
     */
    private String description;

    /**
     * 用户角色列表
     */
    private List<Role> roles;

    /**
     * 功能模块列表
     */
    private List<Module> modules;

    @Data
    public static class Module {
        /**
         * 模块名称
         */
        private String name;

        /**
         * 模块描述
         */
        private String description;

        /**
         * 模块下的功能点列表
         */
        private List<String> features;

        /**
         * 扩展属性
         */
        private Map<String, Object> extra;
    }
}
