package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import lombok.AllArgsConstructor;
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
 * @since 2022-02-22
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RUserSequenceInstruction implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 指令类型，指令类型 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块 ,参考：InstructionTypeEnum
     */
    private InstructionTypeEnum type;

    /**
     * 指令代号
     */
    private String code;

    /**
     * 指令名称
     */
    private String name;

    /**
     * 指令内容
     */
    private String content;

    /**
     * 指令排序
     */
    private Integer sort;

    /**
     * 指令id，对应b_instruction表id
     */
    private Long instructionId;

    /**
     * 用户序列id，对应r_user_sequence表id
     */
    private Long userSequenceId;


}
