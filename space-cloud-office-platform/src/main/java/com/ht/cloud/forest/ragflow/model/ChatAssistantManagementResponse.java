package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;

/**
 * @description: RagFlow聊天助手管理响应体
 */
@Data
public class ChatAssistantManagementResponse extends RagFlowCommonResponse {
    
    /**
     * 创建聊天助手响应数据
     */
    @Data
    public static class CreateChatAssistantResponseData {
        /**
         * 聊天助手ID
         */
        private String id;
        
        /**
         * 聊天助手名称
         */
        private String name;
        
        /**
         * 聊天助手头像
         */
        private String avatar;
        
        /**
         * 聊天助手描述
         */
        private String description;
        
        /**
         * 关联的数据集ID列表
         */
        private List<String> dataset_ids;
        
        /**
         * 是否引用
         */
        private String do_refer;
        
        /**
         * 语言
         */
        private String language;
        
        /**
         * 大语言模型配置
         */
        private ChatAssistantManagementRequest.LLMConfig llm;
        
        /**
         * 提示词配置
         */
        private ChatAssistantManagementRequest.PromptConfig prompt;
        
        /**
         * 提示词类型
         */
        private String prompt_type;
        
        /**
         * 状态
         */
        private String status;
        
        /**
         * 租户ID
         */
        private String tenant_id;
        
        /**
         * 顶部K值
         */
        private Integer top_k;
        
        /**
         * 创建日期
         */
        private String create_date;
        
        /**
         * 创建时间戳
         */
        private Long create_time;
        
        /**
         * 更新日期
         */
        private String update_date;
        
        /**
         * 更新时间戳
         */
        private Long update_time;
    }
    
    /**
     * 列出聊天助手响应数据
     */
    @Data
    public static class ListChatAssistantsResponseData {
        /**
         * 聊天助手列表
         */
        private List<ChatAssistantInfo> assistants;
        
        /**
         * 总数
         */
        private Integer total;
        
        /**
         * 当前页码
         */
        private Integer page;
        
        /**
         * 页面大小
         */
        private Integer page_size;
    }
    
    /**
     * 聊天助手信息
     */
    @Data
    public static class ChatAssistantInfo {
        /**
         * 聊天助手ID
         */
        private String id;
        
        /**
         * 聊天助手名称
         */
        private String name;
        
        /**
         * 聊天助手头像
         */
        private String avatar;
        
        /**
         * 聊天助手描述
         */
        private String description;
        
        /**
         * 关联的数据集ID列表
         */
        private List<String> dataset_ids;
        
        /**
         * 是否引用
         */
        private String do_refer;
        
        /**
         * 语言
         */
        private String language;
        
        /**
         * 大语言模型配置
         */
        private ChatAssistantManagementRequest.LLMConfig llm;
        
        /**
         * 提示词配置
         */
        private ChatAssistantManagementRequest.PromptConfig prompt;
        
        /**
         * 提示词类型
         */
        private String prompt_type;
        
        /**
         * 状态
         */
        private String status;
        
        /**
         * 租户ID
         */
        private String tenant_id;
        
        /**
         * 顶部K值
         */
        private Integer top_k;
        
        /**
         * 创建日期
         */
        private String create_date;
        
        /**
         * 创建时间戳
         */
        private Long create_time;
        
        /**
         * 更新日期
         */
        private String update_date;
        
        /**
         * 更新时间戳
         */
        private Long update_time;
    }
} 