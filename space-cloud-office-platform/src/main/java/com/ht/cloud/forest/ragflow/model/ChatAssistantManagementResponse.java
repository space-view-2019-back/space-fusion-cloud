package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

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
         * 关联的数据集详情列表
         */
        private List<DatasetInfo> datasets;
        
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
        private PromptConfig prompt;
        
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
     * 数据集信息
     */
    @Data
    public static class DatasetInfo {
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
         * 数据块数量
         */
        private Integer chunk_num;
        
        /**
         * 创建日期（格式化字符串，如"Wed, 21 May 2025 11:34:51 GMT"）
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
         * 数据集描述
         */
        private String description;
        
        /**
         * 文档数量
         */
        private Integer doc_num;
        
        /**
         * 嵌入模型ID
         */
        private String embd_id;
        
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
        private ParserConfig parser_config;
        
        /**
         * 解析器ID
         */
        private String parser_id;
        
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
         * Token数量
         */
        private Integer token_num;
        
        /**
         * 更新日期（格式化字符串）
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
    
    /**
     * 解析器配置
     */
    @Data
    public static class ParserConfig {
        /**
         * 自动关键词
         */
        private Integer auto_keywords;
        
        /**
         * 自动问题
         */
        private Integer auto_questions;
        
        /**
         * 分块token数量
         */
        private Integer chunk_token_num;
        
        /**
         * 分隔符
         */
        private String delimiter;
        
        /**
         * 图形RAG配置
         */
        private GraphRagConfig graphrag;
        
        /**
         * HTML表格支持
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
         * 任务页面大小
         */
        private Integer task_page_size;
    }
    
    /**
     * 图形RAG配置
     */
    @Data
    public static class GraphRagConfig {
        /**
         * 是否使用图形RAG
         */
        private Boolean use_graphrag;
    }
    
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
    
    /**
     * 提示词配置
     */
    @Data
    public static class PromptConfig {
        /**
         * 空响应
         */
        private String empty_response;
        
        /**
         * 关键词相似度权重
         */
        private Double keywords_similarity_weight;
        
        /**
         * 开场白
         */
        private String opener;
        
        /**
         * 提示词内容
         */
        private String prompt;
        
        /**
         * 多轮精炼功能
         */
        private Boolean refine_multiturn;
        
        /**
         * 重排序模型
         */
        private String rerank_model;
        
        /**
         * 是否显示引用
         */
        private Boolean show_quote;
        
        /**
         * 相似度阈值
         */
        private Double similarity_threshold;
        
        /**
         * 顶部N个数据块
         */
        private Integer top_n;
        
        /**
         * 是否启用文字转语音功能
         */
        private Boolean tts;
        
        /**
         * 变量列表
         */
        private List<PromptVariableInfo> variables;
    }
    
    /**
     * 提示词变量信息
     */
    @Data
    public static class PromptVariableInfo {
        /**
         * 变量键名
         */
        private String key;
        
        /**
         * 是否可选
         */
        private Boolean optional;
    }
} 