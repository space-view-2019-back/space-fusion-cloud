package com.ht.cloud.model.dto.ef;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ChannelDataNotifyDto {

    /**
     * 卫星代号
     */
    @NotBlank
    private String satelliteIdentify;
    /**
     * 文件路径
     */
    @NotBlank
    private String filePath;

}