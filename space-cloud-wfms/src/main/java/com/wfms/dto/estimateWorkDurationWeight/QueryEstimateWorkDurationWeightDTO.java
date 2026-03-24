package com.wfms.dto.estimateWorkDurationWeight;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.entity.BEstimateWorkDurationWeight;
import com.wfms.enums.WorkTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryEstimateWorkDurationWeightDTO extends Page<BEstimateWorkDurationWeight> {

    private static final long serialVersionUID = 1L;

    /**
     * 型号ID
     */
    @ApiModelProperty(value = "型号ID")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long styleId;

    /**
     * 工作类型
     */
    @ApiModelProperty(value = "工作类型")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private WorkTypeEnum workType;

    /**
     * 专业组ID
     */
    @ApiModelProperty(value = "专业组ID")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long techGroupId;
}
