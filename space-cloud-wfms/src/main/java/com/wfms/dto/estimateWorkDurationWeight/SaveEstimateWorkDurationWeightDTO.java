package com.wfms.dto.estimateWorkDurationWeight;

import com.wfms.enums.WorkTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveEstimateWorkDurationWeightDTO {

    /**
     * 主键ID（修改时必传）
     */
    @ApiModelProperty(value = "主键ID，修改时必传")
    private Long id;

    /**
     * 型号ID
     */
    @ApiModelProperty(value = "型号ID", required = true)
    @NotNull(message = "型号ID不能为空")
    private Long styleId;

    /**
     * 工作类型
     */
    @ApiModelProperty(value = "工作类型", required = true)
    @NotNull(message = "工作类型不能为空")
    private WorkTypeEnum workType;

    /**
     * 专业组ID
     */
    @ApiModelProperty(value = "专业组ID", required = true)
    @NotNull(message = "专业组ID不能为空")
    private Long techGroupId;

    /**
     * 权重
     */
    @ApiModelProperty(value = "权重", required = true)
    @NotNull(message = "权重不能为空")
    private BigDecimal weight;

    private Long loginId;
}
