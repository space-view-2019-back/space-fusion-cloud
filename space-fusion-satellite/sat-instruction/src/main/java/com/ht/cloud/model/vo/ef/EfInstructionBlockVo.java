package com.ht.cloud.model.vo.ef;

import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.enums.InstructionInputType;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class EfInstructionBlockVo {

    /**
     * Id
     */
    private Long id;

    /**
     * 指令描述
     */
    private String description;

    /**
     * 指令类型，1-固定指令 2-可选指令 3-用户输入指令
     */
    private InstructionInputType instructionType;

    /**
     * instructionType1：固定值
     * instructionType2：可选指令项
     */
    private String instructionOption;

    private Integer sort;

    public EfInstructionBlockVo(Long id, String description, InstructionInputType instructionType, String instructionOption) {
        this.id = id;
        this.description = description;
        this.instructionType = instructionType;
        this.instructionOption = instructionOption;
    }

    public static EfInstructionBlockVo makeVo(BInstructionBlockCategoryDetail detail) {
        return new EfInstructionBlockVo(detail.getId(), detail.getDescription(), detail.getInstructionType(), detail.getInstructionOption());
    }


}