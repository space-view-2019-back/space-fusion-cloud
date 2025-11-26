package com.ht.cloud.model.dto.bds;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ReceiveBdsFrameDTO {

    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 北斗短报文数据(78byte）
     */
    @NotBlank
    @Pattern(regexp = "[0-9A-F]{156}")
    private String bdsData;
}