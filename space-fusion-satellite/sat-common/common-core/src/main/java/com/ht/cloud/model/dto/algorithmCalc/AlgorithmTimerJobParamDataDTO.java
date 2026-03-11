package com.ht.cloud.model.dto.algorithmCalc;

import lombok.Data;

import java.util.List;

@Data
public class AlgorithmTimerJobParamDataDTO {
    /**
     * 卫星id
     */
    private List<Long> satelliteIdList;
}
