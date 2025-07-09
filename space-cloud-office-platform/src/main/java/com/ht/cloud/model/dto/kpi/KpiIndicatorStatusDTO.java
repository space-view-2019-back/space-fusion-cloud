package com.ht.cloud.model.dto.kpi;

import com.sf.core.model.enums.EnableStatusEnum;
import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiIndicatorStatusDTO {
    /**
     * 指标ID
     */
    @NotNull(message = "指标ID不能为空")
    private Long id;

    /**
     * 状态: 0-禁用, 1-启用
     */
    @NotNull(message = "状态不能为空")
    private EnableStatusEnum status;
}