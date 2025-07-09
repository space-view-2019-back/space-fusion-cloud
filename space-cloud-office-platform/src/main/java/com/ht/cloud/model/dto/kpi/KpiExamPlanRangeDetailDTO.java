package com.ht.cloud.model.dto.kpi;

import com.ht.cloud.model.entity.BKpiExamineRange;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * KPI考核计划范围数据传输对象
 */
@Data
public class KpiExamPlanRangeDetailDTO {

    /**
     * 范围id
     */
    private Long id;

    /**
     * 用户ID
     */
    @NotEmpty
    private List<KpiExamPlanRangeInfoDTO> assignInfo;

    /**
     * 指标模板ID
     */
    @NotNull
    private Long indicatorTemplateId;

    /**
     * 序号
     */
    @NotNull
    @Min(value = 1, message = "序号不能小于1")
    private Integer sort;

    public BKpiExamineRange transEntity(Long examPlanId){
        return new BKpiExamineRange(id,examPlanId, JacksonUtil.toJsonString(assignInfo),indicatorTemplateId,sort);
    }

}