package com.ht.cloud.model.vo;

import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class InsertInstructionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 指令ID
     */
    private Long id;

    /**
     * 发送类型
     */
    private InsSendTypeEnum sendType;

    /**
     * 数据块包装
     */
    private InsertInsCustomBlockVo dataBlock;

    public InsertInstructionVo(InsertInsCustomBlockVo dataBlock) {
        this.dataBlock = dataBlock;
        this.sendType = InsSendTypeEnum.AUTO;
    }

    public RTelemetryPlanInstruction makeEty(String description, InstructionTypeEnum insType, String content, Integer sort, Long telemetryPlanId, Long insertUserId, Long satelliteId) {
        RTelemetryPlanInstruction telemetryPlanInstruction = new RTelemetryPlanInstruction(insType, content, sort, telemetryPlanId, telemetryPlanId, insertUserId, satelliteId);
        telemetryPlanInstruction.setInstructionId(id);
        telemetryPlanInstruction.setInstructionSendType(sendType);
        telemetryPlanInstruction.setTaskType(TaskTypeEnum.TELEMETRY_PLAN);
        telemetryPlanInstruction.setDescription(description);
        return telemetryPlanInstruction;
    }
}