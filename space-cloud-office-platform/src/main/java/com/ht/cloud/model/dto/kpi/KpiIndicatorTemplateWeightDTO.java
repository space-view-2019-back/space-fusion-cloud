package com.ht.cloud.model.dto.kpi;

import com.sf.core.model.enums.DeleteFlagEnum;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * KPI指标权重数据传输对象
 */
@Data
public class KpiIndicatorTemplateWeightDTO {

    /**
     * ID,没有ID为新增
     */
    private Long id;

    /**
     * 权重值
     */
    @NotNull
    private double weight;

    /**
     * 关联ID
     */
    private Long refId;

    /**
     * 删除标记(为1的化，会进行数据清除)
     */
    @NotNull
    private DeleteFlagEnum delFlag;

    @NotEmpty(message = "指标详情不能为空")
    private List<KpiIndicatorTemplateWeightDTO> detailList;

} 