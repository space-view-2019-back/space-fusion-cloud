package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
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
public class RTemplateBlockCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 指令模板表id
     */
    private Long instructionTemplateId;

    /**
     * 块种类表id
     */
    private Long blockCategoryId;

    /**
     * 块种类排序
     */
    private Integer sort;

    public RTemplateBlockCategory(Long instructionTemplateId, Long blockCategoryId, Integer sort) {
        this.instructionTemplateId = instructionTemplateId;
        this.blockCategoryId = blockCategoryId;
        this.sort = sort;
    }
}
