package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @description: 聊天补全API非流式响应体
 */
@Data
public class ChatCompletionResponse {
    /**
     * 响应ID
     */
    private String id;
    
    /**
     * 选择结果列表
     */
    private List<Choice> choices;
    
    /**
     * 创建时间戳
     */
    private Long created;
    
    /**
     * 使用的模型
     */
    private String model;
    
    /**
     * 对象类型，固定为"chat.completion"
     */
    private String object;
    
    /**
     * 使用情况统计
     */
    private Usage usage;
    
    /**
     * 选择结果
     */
    @Data
    public static class Choice {
        /**
         * 结束原因
         */
        private String finish_reason;
        
        /**
         * 索引
         */
        private Integer index;
        
        /**
         * 日志概率
         */
        private Object logprobs;
        
        /**
         * 消息内容
         */
        private Message message;
    }
    
    /**
     * 消息
     */
    @Data
    public static class Message {
        /**
         * 消息内容
         */
        private String content;
        
        /**
         * 角色
         */
        private String role;
    }
    
    /**
     * 使用情况统计
     */
    @Data
    public static class Usage {
        /**
         * 补全使用的令牌数
         */
        private Integer completion_tokens;
        
        /**
         * 补全令牌详情
         */
        private CompletionTokensDetails completion_tokens_details;
        
        /**
         * 提示使用的令牌数
         */
        private Integer prompt_tokens;
        
        /**
         * 总令牌数
         */
        private Integer total_tokens;
    }
    
    /**
     * 补全令牌详情
     */
    @Data
    public static class CompletionTokensDetails {
        /**
         * 接受的预测令牌数
         */
        private Integer accepted_prediction_tokens;
        
        /**
         * 推理令牌数
         */
        private Integer reasoning_tokens;
        
        /**
         * 拒绝的预测令牌数
         */
        private Integer rejected_prediction_tokens;
    }
    
    /**
     * 错误响应
     */
    @Data
    public static class ErrorResponse {
        /**
         * 错误码
         */
        private Integer code;
        
        /**
         * 错误信息
         */
        private String message;
    }
} 