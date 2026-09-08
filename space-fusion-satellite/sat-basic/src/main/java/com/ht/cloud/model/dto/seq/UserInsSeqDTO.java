package com.ht.cloud.model.dto.seq;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.RUserSequenceInstruction;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "用户指令序列明细请求参数")
public class UserInsSeqDTO {
    /**
     * 指令类型
     */
    @NotNull
    @Schema(description = "指令类型", requiredMode = Schema.RequiredMode.REQUIRED)
    private InstructionTypeEnum type;

    /**
     * 指令代号
     */
    @NotBlank
    @Schema(description = "指令代号", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    /**
     * 指令名称
     */
    @NotBlank
    @Schema(description = "指令名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /**
     * 指令内容
     */
    @NotBlank
    @Schema(description = "指令内容", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;

    /**
     * 指令id，对应b_instruction表id
     */
    @Schema(description = "指令ID（对应b_instruction表）")
    private Long instructionId;

    public RUserSequenceInstruction transEty(Long userSequenceId, Integer sort) {
        return new RUserSequenceInstruction(IdUtil.getSnowflakeNextId(), type, code, name, content, sort, instructionId, userSequenceId);
    }

}
