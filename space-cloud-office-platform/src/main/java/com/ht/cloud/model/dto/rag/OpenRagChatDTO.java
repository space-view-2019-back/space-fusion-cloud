package com.ht.cloud.model.dto.rag;

import com.ht.cloud.enums.OpenChatTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 对外聊天服务请求参数
 */
@Data
public class OpenRagChatDTO {

    /**
     * 业务类型
     */
    @NotNull(message = "type不能为空")
    private OpenChatTypeEnum type;

    /**
     * 用户提问内容
     */
    @NotBlank(message = "message不能为空")
    private String message;

}
