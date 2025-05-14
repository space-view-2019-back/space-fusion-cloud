package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;

/**
 * @description: Chunk检索响应体
 */
@Data
public class ChunkRetrievalResponse extends RagFlowCommonResponse {
    
    /**
     * 检索结果数据
     */
    @Data
    public static class RetrievalResponseData {
        /**
         * 数据块列表
         */
        private List<ChunkData> chunks;
        
        /**
         * 文档聚合信息
         */
        private List<DocAgg> doc_aggs;
        
        /**
         * 总数
         */
        private Integer total;
    }
    
    /**
     * 数据块信息
     */
    @Data
    public static class ChunkData {
        /**
         * 数据块内容
         */
        private String content;
        
        /**
         * 内容LTKS（可能是处理后的内容）
         */
        private String content_ltks;
        
        /**
         * 文档ID
         */
        private String document_id;
        
        /**
         * 文档关键词
         */
        private String document_keyword;
        
        /**
         * 高亮的内容
         */
        private String highlight;
        
        /**
         * 数据块ID
         */
        private String id;
        
        /**
         * 图像ID
         */
        private String image_id;
        
        /**
         * 重要关键词列表
         */
        private List<String> important_keywords;
        
        /**
         * 知识库ID
         */
        private String kb_id;
        
        /**
         * 位置列表
         */
        private List<List<String>> positions;
        
        /**
         * 相似度
         */
        private Double similarity;
        
        /**
         * 术语相似度
         */
        private Double term_similarity;
        
        /**
         * 向量相似度
         */
        private Double vector_similarity;
    }
    
    /**
     * 文档聚合信息
     */
    @Data
    public static class DocAgg {
        /**
         * 数量
         */
        private Integer count;
        
        /**
         * 文档ID
         */
        private String doc_id;
        
        /**
         * 文档名称
         */
        private String doc_name;
    }
} 