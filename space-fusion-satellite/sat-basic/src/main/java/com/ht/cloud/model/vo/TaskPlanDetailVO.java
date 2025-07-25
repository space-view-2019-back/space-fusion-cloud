package com.ht.cloud.model.vo;

import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class TaskPlanDetailVO {

    /**
     * 指令类型
     */
    @NotNull
    private InstructionTypeEnum insType;

    /**
     * 发送类型
     */
    @NotNull
    private InsSendTypeEnum instructionSendType;

    /**
     * 自定义数据快
     */
    private TaskPlanCustomBlockVO dataBlock;

    /**
     * 需要添加的指令id
     */
    private Long insId;

    /**
     * 圈次指令Id
     */
    private Long telemetryPlanInsId;

}
