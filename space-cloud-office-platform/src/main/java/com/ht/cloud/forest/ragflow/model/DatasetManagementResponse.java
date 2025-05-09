package com.ht.cloud.forest.ragflow.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow数据集管理响应体
 * @author: Jason
 * @create: 2025-05-06
 */
@Data
public class DatasetManagementResponse {
    
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    
    /**
     * 响应状态码
     */
    private Integer code;
    
    /**
     * 错误信息，成功时为null
     */
    private String message;
    
    /**
     * 响应数据
     */
    private Object data;
    
    /**
     * 获取指定类型的响应数据
     *
     * @param clazz 目标类型
     * @param <T> 类型参数
     * @return 转换后的数据对象
     */
    public <T> T getData(Class<T> clazz) {
        if (data == null) {
            return null;
        }
        return OBJECT_MAPPER.convertValue(data, clazz);
    }
    
    /**
     * 创建数据集响应数据
     */
    @Data
    public static class CreateDatasetResponseData {
        /**
         * 数据集ID
         */
        private String id;
        
        /**
         * 数据集名称
         */
        private String name;
        
        /**
         * 数据集头像
         */
        private String avatar;
        
        /**
         * 数据集描述
         */
        private String description;
        
        /**
         * 数据块数量
         */
        private Integer chunk_count;
        
        /**
         * 文档数量
         */
        private Integer document_count;
        
        /**
         * Token数量
         */
        private Integer token_num;
        
        /**
         * 分块方法
         */
        private String chunk_method;
        
        /**
         * 创建日期
         */
        private String create_date;
        
        /**
         * 创建时间戳
         */
        private Long create_time;
        
        /**
         * 创建者ID
         */
        private String created_by;
        
        /**
         * 嵌入模型
         */
        private String embedding_model;
        
        /**
         * 语言
         */
        private String language;
        
        /**
         * 页面权重
         */
        private Integer pagerank;
        
        /**
         * 解析器配置
         */
        private Object parser_config;
        
        /**
         * 权限
         */
        private String permission;
        
        /**
         * 相似度阈值
         */
        private Double similarity_threshold;
        
        /**
         * 状态
         */
        private String status;
        
        /**
         * 租户ID
         */
        private String tenant_id;
        
        /**
         * 更新日期
         */
        private String update_date;
        
        /**
         * 更新时间戳
         */
        private Long update_time;
        
        /**
         * 向量相似度权重
         */
        private Double vector_similarity_weight;
    }
} 