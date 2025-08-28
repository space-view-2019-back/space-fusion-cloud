package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.BlockCategoryTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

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
public class BBlockCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 1-指令块 2-数据块
     */
    private BlockCategoryTypeEnum type;

    /**
     * 块种类名称
     */
    private String name;

    /**
     * 块种类描述
     */
    private String description;

    /**
     * 卫星id，对应b_satellite表id
     */
    private Long satelliteId;

    /**
     * 块种类显示顺序
     */
    private Integer sort;

    /**
     * 某一数据块类型中的指令详情
     */
    @TableField(exist = false)
    private List<BInstructionBlockCategoryDetail> instructionBlockCategoryDetailList;

    /**
     * 某一指令块类型中的数据块内容类型详情
     */
    @TableField(exist = false)
    private List<RDataBlockInstructionCategoryType> dataBlockInstructionCategoryTypeList;

    /**
     * 申请ID
     */
    @TableField(exist = false)
    private Long applicationId;

    public BBlockCategory(Long id, BlockCategoryTypeEnum type, String name, String description, Long satelliteId, Integer sort) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.description = description;
        this.satelliteId = satelliteId;
        this.sort = sort;
    }
}
