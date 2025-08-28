package com.ht.cloud.model.bo.excel;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BInstructionGroup;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.sf.core.utils.AESUtil;
import lombok.Data;

@Data
public class IndirectInstructionBo {

    @TableField(value = "序号")
    private String seq;
    @TableField(value = "代号")
    private String code;
    @TableField(value = "指令名称")
    private String name;
    @TableField(value = "直接指令码")
    private String content;
    @TableField(value = "备注")
    private String desc;

    public BInstruction transEntity(BSatellite satellite, BInstructionGroup instructionGroup) {
        BInstruction instruction = new BInstruction();

        instruction.setCode(replaceAllEmpty(code));
        instruction.setName(name + "_" + desc);
        instruction.setContent(AESUtil.encrypt(replaceAllEmpty(content)));

        instruction.setType(InstructionTypeEnum.DIRECT_INSTRUCTION);
        instruction.setStatus(ApplyStatus.APPLY_SUCCESS);
        instruction.setSatelliteId(satellite.getId());
        instruction.setGroupId(instructionGroup.getId());
        instruction.resetVersion();
        return instruction;
    }

    @Override
    public String toString() {
        return "{" +
                "seq='" + seq + '\'' +
                ", code='" + code + '\'' +
                ", name='" + name + '\'' +
                ", content='" + content + '\'' +
                ", desc='" + desc + '\'' +
                '}';
    }

    public String replaceAllEmpty(String input) {
        return input.replaceAll("[^0-9A-Za-z]", "");
    }

    public static void main(String[] args) {
        System.out.println(AESUtil.decrypt("6C2D33886C96E4340E49282345789150699721D6CC626B514AE60F6DD9B21910"));
    }
}
