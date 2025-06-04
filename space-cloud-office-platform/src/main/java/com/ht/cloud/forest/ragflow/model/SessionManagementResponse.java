package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow会话管理响应体
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@Data
public class SessionManagementResponse extends RagFlowCommonResponse {

    /**
     * 会话创建响应数据
     */
    @Data
    public static class SessionCreateResponseData {
        /**
         * 聊天助手ID
         */
        private String chat_id;
        
        /**
         * 会话ID
         */
        private String id;
        
        /**
         * 会话名称
         */
        private String name;
        
        /**
         * 会话消息列表
         */
        private List<MessageData> messages;
        
        /**
         * 创建时间（Unix时间戳）
         */
        private Long create_time;
        
        /**
         * 创建日期（格式化字符串）
         */
        private String create_date;
        
        /**
         * 更新时间（Unix时间戳）
         */
        private Long update_time;
        
        /**
         * 更新日期（格式化字符串）
         */
        private String update_date;
        
        /**
         * 用户ID（可选）
         */
        private String user_id;
    }
    
    /**
     * 会话列表响应数据
     */
    @Data
    public static class SessionData {
        /**
         * 聊天助手ID
         */
        private String chat_id;
        
        /**
         * 会话ID
         */
        private String id;
        
        /**
         * 会话名称
         */
        private String name;
        
        /**
         * 会话消息列表
         */
        private List<MessageData> messages;
        
        /**
         * 创建时间（Unix时间戳）
         */
        private Long create_time;
        
        /**
         * 创建日期（格式化字符串）
         */
        private String create_date;
        
        /**
         * 更新时间（Unix时间戳）
         */
        private Long update_time;
        
        /**
         * 更新日期（格式化字符串）
         */
        private String update_date;
        
        /**
         * 用户ID（可选）
         */
        private String user_id;
    }
    
    /**
     * 交互完成响应数据
     */
    @Data
    public static class CompletionResponseData {
        /**
         * 回答内容
         */
        private String answer;
        
        /**
         * 参考信息
         */
        private ReferenceData reference;
        
        /**
         * 音频二进制数据
         */
        private String audio_binary;
        
        /**
         * 消息ID
         */
        private String id;
        
        /**
         * 会话ID
         */
        private String session_id;
        
        /**
         * 提示词
         */
        private String prompt;
    }
    
    /**
     * 参考信息数据
     */
    @Data
    public static class ReferenceData {
        /**
         * 总数
         */
        private Integer total;
        
        /**
         * 数据块列表
         */
        private List<ChunkData> chunks;
        
        /**
         * 文档统计列表
         */
        private List<DocAgg> doc_aggs;
    }
    
    /**
     * 数据块信息
     */
    @Data
    public static class ChunkData {
        /**
         * 数据块ID
         */
        private String id;
        
        /**
         * 数据块内容
         */
        private String content;
        
        /**
         * 文档ID
         */
        private String document_id;
        
        /**
         * 文档名称
         */
        private String document_name;
        
        /**
         * 数据集ID
         */
        private String dataset_id;
        
        /**
         * 图片ID
         */
        private String image_id;
        
        /**
         * 相似度
         */
        private Double similarity;
        
        /**
         * 向量相似度
         */
        private Double vector_similarity;
        
        /**
         * 术语相似度
         */
        private Double term_similarity;
        
        /**
         * 位置列表
         */
        private List<List<Integer>> positions;
    }
    
    /**
     * 文档统计数据
     */
    @Data
    public static class DocAgg {
        /**
         * 文档名称
         */
        private String doc_name;
        
        /**
         * 文档ID
         */
        private String doc_id;
        
        /**
         * 数量
         */
        private Integer count;
    }
    
    /**
     * 消息数据
     */
    @Data
    public static class MessageData {
        /**
         * 消息内容
         */
        private String content;
        
        /**
         * 消息角色
         */
        private String role;
        
        /**
         * 消息ID
         */
        private String id;
        
        /**
         * 思考内容（可选，仅AI回复可能包含）
         */
        private String think;
        
        /**
         * 回答内容（可选，仅AI回复可能包含）
         */
        private String answer;
        
        /**
         * 创建时间戳（浮点数，毫秒级）
         */
        private Double created_at;
        
        /**
         * 会话ID（可选）
         */
        private String session_id;
        
        /**
         * 对话ID（可选）
         */
        private String conversationId;
        
        /**
         * 引用的文档ID列表（可选）
         */
        private List<String> doc_ids;
        
        /**
         * 引用内容（可选，仅AI回复可能包含）
         */
        private List<ReferenceItemData> reference;
    }
    
    /**
     * 引用条目数据
     */
    @Data
    public static class ReferenceItemData {
        /**
         * 内容
         */
        private String content;
        
        /**
         * 数据集ID
         */
        private String dataset_id;
        
        /**
         * 文档ID
         */
        private String document_id;
        
        /**
         * 文档名称
         */
        private String document_name;
        
        /**
         * 引用ID
         */
        private String id;
        
        /**
         * 图片ID（可选）
         */
        private String image_id;
        
        /**
         * 位置列表
         */
        private List<List<Integer>> positions;
    }
    
    /**
     * Agent会话创建响应数据
     */
    @Data
    public static class AgentSessionResponseData {
        /**
         * Agent ID
         */
        private String agent_id;
        
        /**
         * 会话ID
         */
        private String id;
        
        /**
         * DSL定义
         */
        private Map<String, Object> dsl;
        
        /**
         * 消息列表
         */
        private List<MessageData> message;
        
        /**
         * 来源
         */
        private String source;
        
        /**
         * 用户ID
         */
        private String user_id;
    }
    
    /**
     * 参数定义数据
     */
    @Data
    public static class ParamData {
        /**
         * 参数键
         */
        private String key;
        
        /**
         * 参数名称
         */
        private String name;
        
        /**
         * 是否可选
         */
        private Boolean optional;
        
        /**
         * 参数类型
         */
        private String type;
        
        /**
         * 参数值
         */
        private String value;
    }
    
    /**
     * Agent会话交互响应数据
     */
    @Data
    public static class AgentCompletionResponseData {
        /**
         * 会话ID
         */
        private String session_id;
        
        /**
         * 回答内容
         */
        private String answer;
        
        /**
         * 参考信息
         */
        private List<Object> reference;
        
        /**
         * 参数列表
         */
        private List<ParamData> param;
        
        /**
         * 消息ID
         */
        private String id;
    }
    
    /**
     * 相关问题响应数据
     */
    @Data
    public static class RelatedQuestionsData {
        /**
         * 相关问题列表
         */
        private List<String> questions;
    }
} 