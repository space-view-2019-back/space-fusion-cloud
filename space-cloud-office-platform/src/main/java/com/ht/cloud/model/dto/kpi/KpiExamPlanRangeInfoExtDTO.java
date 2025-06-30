package com.ht.cloud.model.dto.kpi;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * KPI考核计划范围数据传输对象
 */
@Data
public class KpiExamPlanRangeInfoExtDTO extends KpiExamPlanRangeInfoDTO {

    /**
     * 指标模板ID
     * 用户在分配给用户评价详情的时候获取的指标模板ID
     */
    private Long indicatorTemplateId;

}