package com.ht.cloud.model.dto.kpi;

import com.ht.cloud.model.entity.BKpiExamineRange;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * KPI考核计划范围数据传输对象
 */
@Data
public class KpiExamPlanRangeDTO {

    /**
     * 考核计划ID
     */
    @NotNull
    private Long examPlanId;

    /**
     *  考核范围列表
     */
    @NotEmpty
    private List<KpiExamPlanRangeDetailDTO> examPlanDetails;

    public List<BKpiExamineRange> transEntity(){
            return examPlanDetails.stream().map(item->item.transEntity(examPlanId)).toList();
    }

}