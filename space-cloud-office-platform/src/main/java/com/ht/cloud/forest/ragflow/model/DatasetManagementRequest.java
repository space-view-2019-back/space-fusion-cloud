package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow数据集管理请求体
 * @author: Jason
 * @create: 2025-05-06
 */
@Data
public class DatasetManagementRequest {

    /**
     * 创建数据集请求体
     */
    @Data
    public static class CreateDatasetRequest {
        /**
         * 数据集名称（必填）
         * 必须符合以下要求：
         * - 仅包含基本多语言平面（BMP）字符
         * - 最多128个字符
         * - 不区分大小写
         */
        private String name;

        /**
         * 数据集头像（Base64编码）
         * 最多65535个字符
         */
        private String avatar;

        /**
         * 数据集描述
         * 最多65535个字符
         */
        private String description;

        /**
         * 嵌入模型名称
         * 例如："BAAI/bge-large-zh-v1.5@BAAI"
         * 最多255个字符
         * 必须遵循model_name@model_factory格式
         */
        private String embedding_model;

        /**
         * 数据集权限
         * 可选值：
         * - "me"：（默认）仅创建者可管理
         * - "team"：所有团队成员可管理
         */
        private String permission = "me";

        /**
         * 分块方法
         * 可选值：
         * - "naive"：通用（默认）
         * - "book"：书籍
         * - "email"：邮件
         * - "laws"：法律
         * - "manual"：手册
         * - "one"：单文档
         * - "paper"：论文
         * - "picture"：图片
         * - "presentation"：演示文稿
         * - "qa"：问答
         * - "table"：表格
         * - "tag"：标签
         */
        private String chunk_method = "naive";

        /**
         * 页面权重
         * 默认：0
         * 最小值：0
         * 最大值：100
         */
        private Integer pagerank = 0;

        /**
         * 解析器配置
         * 根据不同的chunk_method有不同的配置参数
         */
        private NaiveParserConfig parser_config;
    }

    /**
     * 删除数据集请求体
     */
    @Data
    public static class DeleteDatasetsRequest {
        /**
         * 要删除的数据集ID列表
         */
        private List<String> ids;
    }

    /**
     * 更新数据集请求体
     */
    @Data
    public static class UpdateDatasetRequest {
        /**
         * 数据集名称
         * 必须符合以下要求：
         * - 仅包含基本多语言平面（BMP）字符
         * - 最多128个字符
         * - 不区分大小写
         */
        private String name;

        /**
         * 数据集头像（Base64编码）
         * 最多65535个字符
         */
        private String avatar;

        /**
         * 数据集描述
         * 最多65535个字符
         */
        private String description;

        /**
         * 分块方法（更新时不可修改）
         */
        private String chunk_method;

        /**
         * 嵌入模型名称（更新时不可修改）
         */
        private String embedding_model;

        /**
         * 数据集权限
         * 可选值：
         * - "me"：仅创建者可管理
         * - "team"：所有团队成员可管理
         */
        private String permission;

        /**
         * 页面权重
         * 最小值：0
         * 最大值：100
         */
        private Integer pagerank;

        /**
         * 解析器配置
         */
        private NaiveParserConfig parser_config;
    }

    /**
     * 通用解析器配置（chunk_method为naive时使用）
     */
    @Data
    public static class NaiveParserConfig {
        private Integer auto_keywords = 3;
        private Double filename_embd_weight = 0.1;
        private Integer auto_questions = 0;
        private Integer chunk_token_num = 512;
        private String delimiter = "\\n";
        private Boolean html4excel = false;
        private String layout_recognize = "DeepDOC";
        private List<String> tag_kb_ids;
        private Integer task_page_size = 12;
        private RaptorConfig raptor = new RaptorConfig();
        private GraphRAGConfig graphrag = new GraphRAGConfig();
    }

    @Data
    public static class RaptorConfig {
        private Boolean use_raptor = false;
    }

    @Data
    public static class GraphRAGConfig {
        private Boolean use_graphrag = false;
    }
} 