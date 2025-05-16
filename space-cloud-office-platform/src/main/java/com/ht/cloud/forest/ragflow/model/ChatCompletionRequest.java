package com.ht.cloud.forest.ragflow.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @description: 聊天补全API请求体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatCompletionRequest {
    
    /**
     * 模型名称，必填
     * 服务器会自动解析，可以设置为任意值
     */
    private String model;
    
    /**
     * 历史消息列表，必填
     * 至少包含一条用户角色的消息
     */
    private List<Message> messages;
    
    /**
     * 是否使用流式响应，可选
     * 如果设置为false，则以一次性返回完整响应
     */
    private Boolean stream;
    
    /**
     * 聊天消息结构
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Message {
        /**
         * 角色，可选值：system, user, assistant
         */
        private String role;
        
        /**
         * 消息内容
         */
        private String content;
    }
} 