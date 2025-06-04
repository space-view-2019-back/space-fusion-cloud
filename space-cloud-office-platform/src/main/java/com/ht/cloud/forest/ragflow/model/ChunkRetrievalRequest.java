package com.ht.cloud.forest.ragflow.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @description: Chunk检索请求体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChunkRetrievalRequest {
    
    /**
     * 用户查询或查询关键词，必填
     */
    private String question;
    
    /**
     * 要搜索的数据集ID列表
     * 如果未设置此参数，请确保设置了document_ids
     */
    private List<String> dataset_ids;
    
    /**
     * 要搜索的文档ID列表
     * 确保所有选定的文档使用相同的嵌入模型，否则会发生错误
     * 如果未设置此参数，请确保设置了dataset_ids
     */
    private List<String> document_ids;
    
    /**
     * 指定要显示的数据块页码，默认为1
     */
    private Integer page;
    
    /**
     * 每页最大数据块数量，默认为30
     */
    private Integer page_size;
    
    /**
     * 最小相似度分数，默认为0.2
     */
    private Float similarity_threshold;
    
    /**
     * 向量余弦相似度的权重，默认为0.3
     * 如果x表示向量余弦相似度的权重，则(1-x)是术语相似度权重
     */
    private Float vector_similarity_weight;
    
    /**
     * 参与向量余弦计算的数据块数量，默认为1024
     */
    private Integer top_k;
    
    /**
     * 重排序模型ID
     */
    private String rerank_id;
    
    /**
     * 是否启用基于关键词的匹配，默认为false
     * true: 启用基于关键词的匹配
     * false: 禁用基于关键词的匹配（默认）
     */
    private Boolean keyword;
    
    /**
     * 是否在结果中启用匹配术语的高亮显示，默认为false
     * true: 启用匹配术语的高亮显示
     * false: 禁用匹配术语的高亮显示（默认）
     */
    private Boolean highlight;
} 