package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class BatchSatelliteFormationParamDTO {

    /**
     * 目标卫星ID
     */
    @NotNull(message = "目标卫星ID不能为空")
    private Long satelliteId;

    /**
     * 类型：0-相对相位，1-相对升交点赤经，2-构型基础参数
     */
    @NotNull(message = "类型不能为空")
    private SatelliteFormationParamTypeEnum type;

    /**
     * 基准卫星
     */
    private boolean basic;

}
