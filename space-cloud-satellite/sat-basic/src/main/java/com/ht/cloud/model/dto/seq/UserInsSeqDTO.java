package com.ht.cloud.model.dto.seq;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.RUserSequenceInstruction;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserInsSeqDTO {
    /**
     * 指令类型
     */
    @NotNull
    private InstructionTypeEnum type;

    /**
     * 指令代号
     */
    @NotBlank
    private String code;

    /**
     * 指令名称
     */
    @NotBlank
    private String name;

    /**
     * 指令内容
     */
    @NotBlank
    private String content;

    /**
     * 指令id，对应b_instruction表id
     */
    private Long instructionId;

    public RUserSequenceInstruction transEty(Long userSequenceId, Integer sort) {
        return new RUserSequenceInstruction(IdUtil.getSnowflakeNextId(), type, code, name, content, sort, instructionId, userSequenceId);
    }

}
