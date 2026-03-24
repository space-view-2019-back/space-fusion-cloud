package com.wfms.dto.process;

import com.wfms.entity.BProcessNode;
import com.wfms.enums.WorkTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class UpdateProcessNodeDTO {

    @ApiModelProperty(value = "ID")
    @NotNull(message = "ID")
    private Long id;

    @ApiModelProperty(value = "节点名称")
    private String name;

    @ApiModelProperty(value = "节点专业组ID")
    private Long techGroupId;

    @ApiModelProperty(value = "责任人")
    private Long dutyUserId;

    @ApiModelProperty(value = "审核人")
    private Long approveUserId;

    @ApiModelProperty(value = "工作类型")
    private WorkTypeEnum workType;

    @ApiModelProperty(value = "预计工时")
    private Long estimateWorkDuration;

    public BProcessNode transEty(BProcessNode processNode) {
        processNode.setName(name);
        processNode.setHandleUserId(dutyUserId);
        processNode.setApplyUserId(approveUserId);
        processNode.setWorkType(workType);
        processNode.setEstimateWorkDuration(estimateWorkDuration);
        return processNode;
    }

}
