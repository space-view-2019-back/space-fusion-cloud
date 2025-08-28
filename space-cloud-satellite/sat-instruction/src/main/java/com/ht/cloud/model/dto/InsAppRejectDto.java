package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class InsAppRejectDto {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 描述
     */
    @NotBlank
    private String description;

}
