package com.vibecoding.model.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ErDiagramData {

    /**
     * 节点列表（代表数据库表）
     */
    private List<Node> nodes;

    /**
     * 边列表（代表表之间的关系）
     */
    private List<Edge> edges;

    @Data
    public static class Node {
        /**
         * 节点唯一标识
         */
        private String id;

        /**
         * 表名
         */
        private String label;

        /**
         * 表注释
         */
        private String comment;

        /**
         * 列信息列表
         */
        private List<Map<String, Object>> columns;

        /**
         * 节点位置 x 坐标
         */
        private double x;

        /**
         * 节点位置 y 坐标
         */
        private double y;

        /**
         * 节点宽度
         */
        private double width;

        /**
         * 节点高度
         */
        private double height;
    }

    @Data
    public static class Edge {
        /**
         * 边唯一标识
         */
        private String id;

        /**
         * 起始节点 ID
         */
        private String source;

        /**
         * 目标节点 ID
         */
        private String target;

        /**
         * 关系类型: one-to-one, one-to-many, many-to-many
         */
        private String relationType;

        /**
         * 起始字段
         */
        private String sourceField;

        /**
         * 目标字段
         */
        private String targetField;

        /**
         * 起始端基数标签
         */
        private String sourceCardinality;

        /**
         * 目标端基数标签
         */
        private String targetCardinality;

        /**
         * 标签文字
         */
        private String label;
    }
}
