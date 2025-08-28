package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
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
public class BDataBlockType implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 类型名称
     */
    private String name;

    /**
     * 类型描述
     */
    private String description;

    /**
     * 卫星id，b_satellite表主键
     */
    private Long satelliteId;

    /**
     * 某一数据块类型中的数据块条内容详情
     */
    @TableField(exist = false)
    private List<BDataBlockTypeDetail> dataBlockTypeDetailList;

    public BDataBlockType(Long id, String name, String description, Long satelliteId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.satelliteId = satelliteId;
    }
}
