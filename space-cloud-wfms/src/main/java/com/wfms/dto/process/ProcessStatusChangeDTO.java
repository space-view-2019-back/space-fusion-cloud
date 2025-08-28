package com.wfms.dto.process;

import com.wfms.enums.ProcessNodeStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProcessStatusChangeDTO {


    @NotNull(message = "流程ID")
    private Long dataId;

    /**
     * 状态 目前支持这2中
     * START(2, "已启动"),
     * STOP(7, "终止"),
     */
    @NotNull(message = "状态")
    private ProcessNodeStatusEnum status;

}
