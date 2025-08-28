package com.ht.cloud.model.dto.ins;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.RUserSequenceInstruction;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InstructionSeqDTO {


    @NotBlank(message = "指令类型不能为空")
    @TableField("指令类型")
    private String insType;

    @TableField("指令代号")
    private String insCode;

    @TableField("星上代号")
    private String fileCode;

    @TableField("指令名称")
    private String insName;

    @TableField("指令内容")
    private String insContent;

    private Long insId;

    private Integer sort;

    public RUserSequenceInstruction transSeqIns() {
        RUserSequenceInstruction userSequenceInstruction = new RUserSequenceInstruction();
        userSequenceInstruction.setInstructionId(insId);
        userSequenceInstruction.setType(InstructionTypeEnum.getEnum(insType));
        userSequenceInstruction.setCode(insCode);
        userSequenceInstruction.setName(insName);
        userSequenceInstruction.setContent(insContent);
        return userSequenceInstruction;
    }


    public InstructionSeqDTO(String insType, String fileCode, String insCode, String insName, String insContent) {
        this.insType = insType;
        this.fileCode = fileCode;
        this.insCode = insCode;
        this.insName = insName;
        this.insContent = insContent;
    }
}
