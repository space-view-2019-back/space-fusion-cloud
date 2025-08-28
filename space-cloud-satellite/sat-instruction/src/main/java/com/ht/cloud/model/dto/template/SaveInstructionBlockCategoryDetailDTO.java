package com.ht.cloud.model.dto.template;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.entity.BBlockCategory;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BInstructionBlockCategoryDetail;
import com.ht.cloud.model.enums.InstructionInputType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

@Data
@EqualsAndHashCode(callSuper = false)
public class SaveInstructionBlockCategoryDetailDTO {


    /**
     * 指令描述
     */
    private String description;

    /**
     * 指令类型，1-固定指令 2-可选指令 3-用户输入指令
     */
    @NotNull
    private InstructionInputType instructionType;

    /**
     * instructionType1：固定值
     * instructionType2：可选指令项
     */
    private String instructionOption;

    /**
     * instructionType2：可选指令默认值
     * instructionType3：用户输入指令默认值
     */
    private String instructionDefault;

    /**
     * 1-时间偏移基于任务开始时间 2-时间偏移基于任务结束时间
     */
    @NotNull
    private Integer offsetTimeType;

    /**
     * 指令相对于星时的偏移量
     */
    @NotNull
    private Integer offsetTime;


    /**
     * 对外开放API
     */
    private boolean openApi;

    public BInstructionBlockCategoryDetail transEty(Long categoryId) {
        Long id = IdUtil.getSnowflakeNextId();
        return new BInstructionBlockCategoryDetail(id, description, instructionType, instructionOption, instructionDefault, offsetTimeType, offsetTime, categoryId, openApi);
    }

}
