package com.ht.cloud.model.dto.formation;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UseOrbitalDataDTO {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 是否使用
     */
    private boolean useData;

}