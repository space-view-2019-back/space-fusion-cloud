package com.ht.cloud.model.vo;

import com.ht.cloud.model.enums.InstructionTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InsertInsCustomBlockVo {

    /**
     * 数据块内容
     */
    @NotBlank
    private String content;

    /**
     * 数据块描述
     */
    @NotNull
    private String description;

    /**
     * 插入类型
     * 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块
     */
    @NotNull
    private InstructionTypeEnum insType;

    public void fromTm() {
        insType = InstructionTypeEnum.INDIRECT_INSTRUCTION;
    }

}
