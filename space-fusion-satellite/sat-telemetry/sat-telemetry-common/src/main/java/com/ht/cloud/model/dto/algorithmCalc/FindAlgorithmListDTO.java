package com.ht.cloud.model.dto.algorithmCalc;

import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class FindAlgorithmListDTO {

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 触发时机类型
     */
    private TriggerTimingTypeEnum triggerTimingType;

    /**
     * 触发时机类型 List
     */
    private List<TriggerTimingTypeEnum> triggerTimingTypeList;

    /**
     * 算法卫星id
     */
    private Long algorithmSatelliteId;

    /**
     * 算法卫星id List
     */
    private List<Long> algorithmSatelliteIdList;

}