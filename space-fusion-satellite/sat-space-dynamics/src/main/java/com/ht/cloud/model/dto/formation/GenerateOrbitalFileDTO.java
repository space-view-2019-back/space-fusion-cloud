package com.ht.cloud.model.dto.formation;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class GenerateOrbitalFileDTO {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 是否包含预报数据
     */
    private boolean forecastData;

}