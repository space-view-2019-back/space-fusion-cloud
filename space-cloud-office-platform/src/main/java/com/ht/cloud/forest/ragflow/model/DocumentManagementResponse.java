package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow文档管理响应体
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@Data
public class DocumentManagementResponse extends RagFlowCommonResponse {

    /**
     * 上传文档响应数据
     */
    @Data
    public static class UploadDocumentResponseData {
        /**
         * 文档ID
         */
        private String id;

        /**
         * 文档名称
         */
        private String name;

        /**
         * 文档类型
         */
        private String type;

        /**
         * 文档大小
         */
        private Long size;

        /**
         * 文档位置
         */
        private String location;

        /**
         * 缩略图
         */
        private String thumbnail;

        /**
         * 数据集ID
         */
        private String dataset_id;

        /**
         * 创建者ID
         */
        private String created_by;

        /**
         * 分块方法
         */
        private String chunk_method;

        /**
         * 文档状态
         */
        private String run;

        /**
         * 解析配置
         */
        private ParserConfig parser_config;

        /**
         * 解析配置
         */
        @Data
        public static class ParserConfig {
            /**
             * 分块token数量
             */
            private Integer chunk_token_num;

            /**
             * 分隔符
             */
            private String delimiter;

            /**
             * Excel是否转HTML
             */
            private Boolean html4excel;

            /**
             * 布局识别方法
             */
            private String layout_recognize;

            /**
             * Raptor配置
             */
            private RaptorConfig raptor;

            /**
             * Raptor配置
             */
            @Data
            public static class RaptorConfig {
                /**
                 * 是否使用Raptor
                 */
                private Boolean use_raptor;
            }
        }
    }
    
    /**
     * 文档列表响应数据
     */
    @Data
    public static class ListDocumentsResponseData {
        /**
         * 文档列表
         */
        private List<DocumentInfo> docs;
        
        /**
         * 总数
         */
        private Integer total;
        
        /**
         * 文档信息
         */
        @Data
        public static class DocumentInfo {
            /**
             * 文档ID
             */
            private String id;
            
            /**
             * 文档名称
             */
            private String name;
            
            /**
             * 文档类型
             */
            private String type;
            
            /**
             * 文档大小
             */
            private Long size;
            
            /**
             * 文档位置
             */
            private String location;
            
            /**
             * 缩略图
             */
            private String thumbnail;
            
            /**
             * 数据集ID
             */
            private String knowledgebase_id;
            
            /**
             * 创建者ID
             */
            private String created_by;
            
            /**
             * 分块方法
             */
            private String chunk_method;
            
            /**
             * 运行状态
             */
            private String run;
            
            /**
             * 解析器配置
             */
            private UploadDocumentResponseData.ParserConfig parser_config;
            
            /**
             * 分块数量
             */
            private Integer chunk_count;
            
            /**
             * token数量
             */
            private Integer token_count;
            
            /**
             * 处理开始时间
             */
            private String process_begin_at;
            
            /**
             * 处理持续时间
             */
            private Double process_duation;
            
            /**
             * 处理进度
             */
            private Double progress;
            
            /**
             * 进度消息
             */
            private String progress_msg;
            
            /**
             * 来源类型
             */
            private String source_type;
            
            /**
             * 状态
             */
            private String status;
            
            /**
             * 创建时间
             */
            private Long create_time;
            
            /**
             * 创建日期
             */
            private String create_date;
            
            /**
             * 更新时间
             */
            private Long update_time;
            
            /**
             * 更新日期
             */
            private String update_date;
        }
    }
}