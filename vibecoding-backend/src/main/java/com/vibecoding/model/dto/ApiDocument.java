package com.vibecoding.model.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ApiDocument {

    /**
     * API 文档模块列表
     */
    private List<ApiModule> modules;

    @Data
    public static class ApiModule {
        /**
         * 模块名称
         */
        private String name;

        /**
         * 模块描述
         */
        private String description;

        /**
         * 接口列表
         */
        private List<Api> apis;
    }

    @Data
    public static class Api {
        /**
         * 接口名称
         */
        private String name;

        /**
         * 接口描述
         */
        private String description;

        /**
         * HTTP 方法: GET, POST, PUT, DELETE
         */
        private String method;

        /**
         * 接口路径
         */
        private String path;

        /**
         * 请求参数列表
         */
        private List<Param> requestParams;

        /**
         * 请求体结构
         */
        private Object requestBody;

        /**
         * 响应体结构
         */
        private Object responseBody;

        /**
         * 备注
         */
        private String remark;
    }

    @Data
    public static class Param {
        private String name;
        private String type;
        private String location;
        private boolean required;
        private String description;
        private Map<String, Object> extra;
    }
}
