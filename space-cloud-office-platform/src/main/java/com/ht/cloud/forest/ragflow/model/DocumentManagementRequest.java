package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow文档管理请求体
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@Data
public class DocumentManagementRequest {


    /**
     * 创建数据集请求体
     */
    @Data
    public static class UploadDocumentRequest {
        /**
         * 文件
         */
        private File file;

        /**
         * 数据集ID
         */
        private String datasetId;
    }

    /**
     * 解析文档请求体
     */
    @Data
    public static class ParseDocumentRequest {
        /**
         * 文档ID列表（必填）
         */
        private List<String> document_ids;
    }
    
    /**
     * 更新文档请求体
     */
    @Data
    public static class UpdateDocumentRequest {
        /**
         * 文档名称
         */
        private String name;
        
        /**
         * 元数据字段
         */
        private Map<String, Object> meta_fields;
        
        /**
         * 分块方法
         * 可选值: "naive"(通用), "manual"(手动), "qa"(问答), "table"(表格), 
         * "paper"(论文), "book"(书籍), "laws"(法律), "presentation"(演示),
         * "picture"(图片), "one"(单个), "email"(邮件)
         */
        private String chunk_method;
        
        /**
         * 解析配置
         */
        private ParserConfig parser_config;
        
        /**
         * Raptor配置
         */
        @Data
        public static class ParserConfig {
            /**
             * 分块token数量（默认256）
             */
            private Integer chunk_token_count;
            
            /**
             * 布局识别（默认true）
             */
            private Boolean layout_recognize;
            
            /**
             * Excel是否转HTML（默认false）
             */
            private Boolean html4excel;
            
            /**
             * 分隔符（默认"\n"）
             */
            private String delimiter;
            
            /**
             * 任务页面大小（默认12，仅PDF适用）
             */
            private Integer task_page_size;
            
            /**
             * Raptor特定设置
             */
            private RaptorConfig raptor;
            
            /**
             * Raptor配置
             */
            @Data
            public static class RaptorConfig {
                /**
                 * 是否使用Raptor（默认false）
                 */
                private Boolean use_raptor;
            }
        }
    }
    
    /**
     * 删除文档请求体
     */
    @Data
    public static class DeleteDocumentsRequest {
        /**
         * 要删除的文档ID列表
         * 如果未指定，将删除指定数据集中的所有文档
         */
        private List<String> ids;
    }
    
    /**
     * 停止解析文档请求体
     */
    @Data
    public static class StopParsingDocumentsRequest {
        /**
         * 要停止解析的文档ID列表（必填）
         */
        private List<String> document_ids;
    }
}