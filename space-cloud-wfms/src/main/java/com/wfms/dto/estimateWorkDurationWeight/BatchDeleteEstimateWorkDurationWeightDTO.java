package com.wfms.dto.estimateWorkDurationWeight;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BatchDeleteEstimateWorkDurationWeightDTO {

    /**
     * 要删除的记录ID列表
     */
    @ApiModelProperty(value = "记录ID列表", required = true)
    @NotEmpty(message = "ID列表不能为空")
    private List<Long> ids;
}
