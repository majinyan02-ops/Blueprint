package com.vibecoding.model.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class DatabaseDesign {

    /**
     * 表结构列表
     */
    private List<Table> tables;

    /**
     * 完整的建表 SQL 语句
     */
    private String createSQL;

    /**
     * ER 关系列表
     */
    private List<ErRelation> erRelations;

    @Data
    public static class Table {
        /**
         * 表名
         */
        private String name;

        /**
         * 表注释
         */
        private String comment;

        /**
         * 列定义列表
         */
        private List<Column> columns;

        /**
         * 索引列表
         */
        private List<Index> indexes;
    }

    @Data
    public static class Column {
        private String name;
        private String type;
        private String comment;
        private boolean nullable;
        private boolean primaryKey;
        private boolean autoIncrement;
        private String defaultValue;
        private int length;
    }

    @Data
    public static class Index {
        private String name;
        private String type;
        private List<String> columns;
    }

    @Data
    public static class ErRelation {
        private String from;
        private String to;
        private String type;
        private String fromField;
        private String toField;
        private Map<String, Object> extra;
    }
}
