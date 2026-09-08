package com.ht.cloud.model.vo;

import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "任务计划明细请求参数")
public class TaskPlanDetailVO {

    /**
     * 指令类型
     */
    @NotNull
    @Schema(description = "指令类型", requiredMode = Schema.RequiredMode.REQUIRED)
    private InstructionTypeEnum insType;

    /**
     * 发送类型
     */
    @NotNull
    @Schema(description = "指令发送类型", requiredMode = Schema.RequiredMode.REQUIRED)
    private InsSendTypeEnum instructionSendType;

    /**
     * 自定义数据快
     */
    @Schema(description = "自定义数据块")
    private TaskPlanCustomBlockVO dataBlock;

    /**
     * 需要添加的指令id
     */
    @Schema(description = "需要添加的指令ID")
    private Long insId;

    /**
     * 圈次指令Id
     */
    @Schema(description = "圈次指令ID")
    private Long telemetryPlanInsId;

}
