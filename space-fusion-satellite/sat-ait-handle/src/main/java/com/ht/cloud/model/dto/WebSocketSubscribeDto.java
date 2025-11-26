package com.ht.cloud.model.dto;

import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;


@Data
@NoArgsConstructor
@AllArgsConstructor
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

}
