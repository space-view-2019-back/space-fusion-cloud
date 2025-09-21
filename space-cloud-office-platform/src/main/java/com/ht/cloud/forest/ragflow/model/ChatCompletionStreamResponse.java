package com.ht.cloud.forest.ragflow.model;

import lombok.Data;

import java.util.List;

/**
 * @description: 聊天补全API流式响应体
 */
@Data
public class ChatCompletionStreamResponse {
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
     * 对象类型，固定为"chat.completion.chunk"
     */
    private String object;
    
    /**
     * 系统指纹
     */
    private String system_fingerprint;
    
    /**
     * 使用情况统计（仅在最后一个数据块中有值）
     */
    private Usage usage;
    
    /**
     * 选择结果
     */
    @Data
    public static class Choice {
        /**
         * 增量内容
         */
        private Delta delta;
        
        /**
         * 结束原因，仅在最后一个数据块中有值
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
    }
    
    /**
     * 增量内容
     */
    @Data
    public static class Delta {
        /**
         * 消息内容
         */
        private String content;
        
        /**
         * 角色，仅在第一个数据块中有值
         */
        private String role;
        
        /**
         * 函数调用，未使用
         */
        private Object function_call;
        
        /**
         * 工具调用，未使用
         */
        private Object tool_calls;
    }
    
    /**
     * 使用情况统计
     */
    @Data
    public static class Usage {
        /**
         * 提示使用的令牌数
         */
        private Integer prompt_tokens;
        
        /**
         * 补全使用的令牌数
         */
        private Integer completion_tokens;
        
        /**
         * 总令牌数
         */
        private Integer total_tokens;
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