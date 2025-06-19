package com.ht.cloud.model.dto.kpi;

import com.ht.cloud.model.entity.BKpiExamineRange;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * KPI考核计划范围数据传输对象
 */
@Data
public class KpiExamPlanRangeInfoDTO {

    /**
     * 数据ID
     */
    @NotEmpty
    private List<Long> dataIds;

    /**
     * 是否为用户成员
     */
    @NotNull
    private boolean user;

}