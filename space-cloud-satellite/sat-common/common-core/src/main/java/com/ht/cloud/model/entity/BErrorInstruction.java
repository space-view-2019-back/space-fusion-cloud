package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.ErrorInsTypeEnum;
import lombok.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class BErrorInstruction implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 类型，1-故障指令 2-条件分支 3-指令组
     */
    private ErrorInsTypeEnum type;

    /**
     * 指令id，对应b_instruction表，与指令内容二选一
     */
    private Long instructionId;

    /**
     * 指令发送顺序
     */
    private Integer sort;

    /**
     * 故障id，对应b_error表id
     */
    private Long errorId;

    /**
     * 父级id
     */
    private Long parentId;


    @TableField(exist = false)
    @Builder.Default
    private List<BWatchRule> watchRuleList = new ArrayList<>();
}
