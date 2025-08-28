package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
public class RDataBlockInstructionCategoryType implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 数据块种类id，对应b_data_block_category表id
     */
    private Long categoryId;

    /**
     * 数据块类型id，对应b_data_block_type表id
     */
    private Long typeId;

    /**
     * 1-时间偏移基于任务开始时间 2-时间偏移基于任务结束时间
     */
    private Integer offsetTimeType;

    /**
     * 数据块中内容相对于星时的偏移量
     */
    private Integer offsetTime;

    /**
     * 数据块中各内容描述
     */
    private String description;

    /**
     * 数据块中内容的虚拟信道识别字，十六进制
     */
    private String channelCode;

    /**
     * 数据块中各类型内容排序
     */
    private Integer sort;

    /**
     * typeId对应的数据块类型
     */
    @TableField(exist = false)
    private BDataBlockType dataBlockType;

    /**
     * 申请ID
     */
    @TableField(exist = false)
    private Long applicationId;

    public RDataBlockInstructionCategoryType(Long id, Long categoryId, Long typeId, Integer offsetTimeType, Integer offsetTime, String description, String channelCode, Integer sort) {
        this.id = id;
        this.categoryId = categoryId;
        this.typeId = typeId;
        this.offsetTimeType = offsetTimeType;
        this.offsetTime = offsetTime;
        this.description = description;
        this.channelCode = channelCode;
        this.sort = sort;
    }
}
