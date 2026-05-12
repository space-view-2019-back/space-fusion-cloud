package com.ht.cloud.model.dto.socket;

import com.ht.cloud.model.enums.AitWebSocketTypeEnum;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class AitWebSocketSubscribeDto {

    /**
     * 订阅参数
     */
    @NotBlank
    private String params;

    /**
     * 推送类型
     */
    @NonNull
    private AitWebSocketTypeEnum type;

}
