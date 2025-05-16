package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;

/**
 * @program: space-fusion-cloud
 * @description: RagFlow会话管理请求体
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@Data
public class SessionManagementRequest {

    /**
     * 创建会话请求体
     */
    @Data
    public static class CreateSessionRequest {
        /**
         * 会话名称
         */
        private String name;
        
        /**
         * 用户自定义ID（可选）
         */
        private String user_id;
    }
    
    /**
     * 更新会话请求体
     */
    @Data
    public static class UpdateSessionRequest {
        /**
         * 修改后的会话名称
         */
        private String name;
        
        /**
         * 用户自定义ID（可选）
         */
        private String user_id;
    }
    
    /**
     * 删除会话请求体
     */
    @Data
    public static class DeleteSessionsRequest {
        /**
         * 要删除的会话ID列表
         * 如果未指定，将删除指定聊天助手下的所有会话
         */
        private List<String> ids;
    }
    
    /**
     * 会话交互请求体
     */
    @Data
    public static class ConverseRequest {
        /**
         * 用户提问
         */
        private String question;
        
        /**
         * 是否使用流式输出，默认为true
         */
        private Boolean stream;
        
        /**
         * 会话ID（可选，不提供时将生成新会话）
         */
        private String session_id;
        
        /**
         * 用户自定义ID（可选）
         */
        private String user_id;
    }
    
    /**
     * Agent会话请求体
     */
    @Data
    public static class AgentSessionRequest {
        /**
         * 用户自定义ID（可选）
         */
        private String user_id;
        
        /**
         * 额外参数（取决于Agent的Begin组件定义）
         */
        private Object parameters;
    }
    
    /**
     * Agent会话交互请求体
     */
    @Data
    public static class AgentConverseRequest {
        /**
         * 用户提问
         */
        private String question;
        
        /**
         * 是否使用流式输出，默认为true
         */
        private Boolean stream;
        
        /**
         * 会话ID
         */
        private String session_id;
        
        /**
         * 用户自定义ID（可选）
         */
        private String user_id;
        
        /**
         * 是否同步DSL更改，默认为false
         */
        private Boolean sync_dsl;
    }
    
    /**
     * 相关问题请求体
     */
    @Data
    public static class RelatedQuestionsRequest {
        /**
         * 原始用户问题
         */
        private String question;
    }
} 