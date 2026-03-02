package com.ht.cloud.model.dto.algorithmCalc;

import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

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

}