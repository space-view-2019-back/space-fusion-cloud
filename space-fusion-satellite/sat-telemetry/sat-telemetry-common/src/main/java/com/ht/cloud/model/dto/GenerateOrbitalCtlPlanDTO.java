package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class GenerateOrbitalCtlPlanDTO {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 数据KEY
     */
    private String key;

}