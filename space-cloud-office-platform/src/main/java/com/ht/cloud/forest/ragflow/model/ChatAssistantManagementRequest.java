package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @description: RagFlow聊天助手管理请求体
 */
@Data
public class ChatAssistantManagementRequest {

    /**
     * 创建聊天助手请求体
     */
    @Data
    public static class CreateChatAssistantRequest {
        /**
         * 聊天助手名称（必填）
         */
        private String name;
        
        /**
         * 聊天助手头像（Base64编码）
         */
        private String avatar;
        
        /**
         * 关联的数据集ID列表
         */
        private List<String> dataset_ids;
        
        /**
         * 大语言模型配置
         */
        private LLMConfig llm;
        
        /**
         * 提示词配置
         */
        private PromptConfig prompt;
    }
    
    /**
     * 更新聊天助手请求体
     */
    @Data
    public static class UpdateChatAssistantRequest {
        /**
         * 聊天助手名称
         */
        private String name;
        
        /**
         * 聊天助手头像（Base64编码）
         */
        private String avatar;
        
        /**
         * 关联的数据集ID列表
         */
        private List<String> dataset_ids;
        
        /**
         * 大语言模型配置
         */
        private LLMConfig llm;
        
        /**
         * 提示词配置
         */
        private PromptConfig prompt;
    }
    
    /**
     * 删除聊天助手请求体
     */
    @Data
    public static class DeleteChatAssistantsRequest {
        /**
         * 要删除的聊天助手ID列表
         */
        private List<String> ids;
    }
    
    /**
     * 大语言模型配置
     */
    @Data
    public static class LLMConfig {
        /**
         * 模型名称
         * 如果未设置，则使用用户默认的聊天模型
         */
        private String model_name;
        
        /**
         * 温度参数（控制随机性）
         * 较低的温度导致更保守的响应，而较高的温度产生更具创造性和多样性的响应
         * 默认值：0.1
         */
        private Float temperature = 0.1f;
        
        /**
         * Top-P参数（核采样）
         * 设置阈值以选择较小的词集进行采样，专注于最可能的词
         * 默认值：0.3
         */
        private Float top_p = 0.3f;
        
        /**
         * 存在惩罚参数
         * 通过惩罚已经出现在对话中的词，阻止模型重复相同的信息
         * 默认值：0.4
         */
        private Float presence_penalty = 0.4f;
        
        /**
         * 频率惩罚参数
         * 类似于存在惩罚，减少模型频繁重复相同词的倾向
         * 默认值：0.7
         */
        private Float frequency_penalty = 0.7f;
    }
    
    /**
     * 提示词配置
     */
    @Data
    public static class PromptConfig {
        /**
         * 相似度阈值
         * 设置用户查询与数据块之间的相似度阈值
         * 如果相似度分数低于此阈值，相应的数据块将从结果中排除
         * 默认值：0.2
         */
        private Float similarity_threshold = 0.2f;
        
        /**
         * 关键词相似度权重
         * 设置混合相似度分数中关键词相似度的权重
         * 默认值：0.7
         */
        private Float keywords_similarity_weight = 0.7f;
        
        /**
         * 顶部N个数据块
         * 指定将提供给LLM的相似度分数高于阈值的顶部N个数据块的数量
         * 默认值：6
         */
        private Integer top_n = 6;
        
        /**
         * 变量列表
         * 用于Chat配置的System字段中的变量
         * "knowledge"是保留变量，表示检索到的数据块
         * System中的所有变量都应用大括号括起来
         */
        private List<Variable> variables;
        
        /**
         * 重排序模型
         * 如果未指定，将使用向量余弦相似度；否则，将使用重排序分数
         */
        private String rerank_model = "";
        
        /**
         * 顶部K值
         * 指根据特定排序标准重新排序或选择列表中前k个项目的过程
         * 默认值：1024
         */
        private Integer top_k = 1024;
        
        /**
         * 空响应
         * 如果在数据集中找不到与用户问题相关的内容，将使用此作为响应
         * 如果希望LLM在找不到内容时即兴发挥，请将此留空
         */
        private String empty_response = "Sorry! No relevant content was found in the knowledge base!";
        
        /**
         * 开场白
         * 对用户的开场问候语
         * 默认值："Hi! I am your assistant, can I help you?"
         */
        private String opener = "Hi! I'm your assistant, what can I do for you?";
        
        /**
         * 是否显示引用
         * 指示是否应显示文本来源
         * 默认值：true
         */
        private Boolean show_quote = true;
        
        /**
         * 提示词内容
         */
        private String prompt = "You are an intelligent assistant. Please summarize the content of the knowledge base to answer the question. Please list the data in the knowledge base and answer in detail. When all knowledge base content is irrelevant to the question, your answer must include the sentence \"The answer you are looking for is not found in the knowledge base!\" Answers need to consider chat history.\n";
    }
    
    /**
     * 变量结构
     */
    @Data
    public static class Variable {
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