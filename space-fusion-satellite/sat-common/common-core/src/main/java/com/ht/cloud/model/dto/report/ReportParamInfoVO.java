package com.ht.cloud.model.dto.report;

import com.ht.cloud.model.enums.ReportParamTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportParamInfoVO {

    /**
     * 参数id
     */
    private Long paramId;

    /**
     * 统计方式
     */
    private ReportParamTypeEnum paramType;


    /**
     * 最小值
     */
    private Double minValue;

    /**
     * 最大值
     */
    private Double maxValue;

    /**
     * 状态值Set
     */
    private Set<Double> statusSet;

    public ReportParamInfoVO(Long paramId, ReportParamTypeEnum paramType) {
        this.paramId = paramId;
        this.paramType = paramType;
    }

}