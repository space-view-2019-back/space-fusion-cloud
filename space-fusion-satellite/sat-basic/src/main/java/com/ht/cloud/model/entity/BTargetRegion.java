package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-06-04
 */
@Getter
@Setter
@TableName("b_target_region")
@NoArgsConstructor
public class BTargetRegion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 名称
     */
    private String name;

    /**
     * 类型
     */
    private String type;

    /**
     * 面积
     */
    private Double area;

    /**
     * 描述
     */
    private String description;

    /**
     * 点位信息
     */
    private String regionInfo;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 创建人
     */
    private Long createUserId;

    public BTargetRegion(Long id, String name, String type, Double area, String description, String regionInfo) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.area = area;
        this.description = description;
        this.regionInfo = regionInfo;
    }
}
