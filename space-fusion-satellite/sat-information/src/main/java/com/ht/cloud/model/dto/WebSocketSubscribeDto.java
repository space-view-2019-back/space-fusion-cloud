package com.ht.cloud.model.dto;

import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NonNull;


@Data
public class WebSocketSubscribeDto {

    /**
     * 订阅参数
     */
    @NotBlank
    private String params;

    /**
     * 推送类型
     */
    @NonNull
    private WebSocketPushTypeEnum type;

    public WebSocketSubscribeDto() {
    }
}
