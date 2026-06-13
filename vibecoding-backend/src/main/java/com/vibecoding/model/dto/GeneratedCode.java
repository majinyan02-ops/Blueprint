package com.vibecoding.model.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class GeneratedCode {

    /**
     * 项目类型
     */
    private String projectType;

    /**
     * 技术栈
     */
    private List<String> techStack;

    /**
     * 生成的文件列表
     */
    private List<CodeFile> files;

    /**
     * 项目说明
     */
    private String description;

    /**
     * 运行说明
     */
    private String runInstructions;

    @Data
    public static class CodeFile {
        /**
         * 文件路径
         */
        private String path;

        /**
         * 文件名称
         */
        private String name;

        /**
         * 文件内容
         */
        private String content;

        /**
         * 文件类型 (java, xml, yml, etc.)
         */
        private String type;

        /**
         * 文件描述
         */
        private String description;
    }
}
