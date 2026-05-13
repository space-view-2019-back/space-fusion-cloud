package com.ht.cloud.model.dto.algorithmCalc;

import com.ht.cloud.model.enums.algorithmCalc.QueryAuthParamSourceEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class QueryAlgorithmPackageDTO {

    /**
     * 卫星id
     */
    private Long satelliteId;


    /**
     * 触发时机类型 List not in
     */
    private List<TriggerTimingTypeEnum> triggerTimingTypeNotInList;

}