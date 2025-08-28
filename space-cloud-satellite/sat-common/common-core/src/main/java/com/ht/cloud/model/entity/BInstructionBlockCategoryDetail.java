package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.InstructionInputType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-06
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BInstructionBlockCategoryDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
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

    /**
     * instructionType2：可选指令默认值
     * instructionType3：用户输入指令默认值
     */
    private String instructionDefault;

    /**
     * 1-时间偏移基于任务开始时间 2-时间偏移基于任务结束时间
     */
    private Integer offsetTimeType;

    /**
     * 指令相对于星时的偏移量
     */
    private Integer offsetTime;

    /**
     * 指令块种类表id，对应b_block_category表id
     */
    private Long categoryId;

    /**
     * 对外开放API
     */
    private boolean openApi;

    /**
     * 固定指令对应的BInstruction对象
     */
    @TableField(exist = false)
    private BInstruction instruction;

    /**
     * 申请ID
     */
    @TableField(exist = false)
    private Long applicationId;

    public BInstructionBlockCategoryDetail(Long id, String description, InstructionInputType instructionType, String instructionOption, String instructionDefault, Integer offsetTimeType, Integer offsetTime, Long categoryId, boolean openApi) {
        this.id = id;
        this.description = description;
        this.instructionType = instructionType;
        this.instructionOption = instructionOption;
        this.instructionDefault = instructionDefault;
        this.offsetTimeType = offsetTimeType;
        this.offsetTime = offsetTime;
        this.categoryId = categoryId;
        this.openApi = openApi;
    }
}
