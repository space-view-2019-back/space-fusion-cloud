package com.ht.cloud.model.dto.rag;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 对外聊天服务请求参数
 */
@Data
public class OpenRagChatDTO {

    /**
     * 用户提问内容
     */
    @NotBlank(message = "message不能为空")
    private String message;

}
