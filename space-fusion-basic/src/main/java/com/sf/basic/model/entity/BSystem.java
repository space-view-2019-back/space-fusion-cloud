package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.core.model.enums.BooleanFlagEnum;
import com.sf.basic.model.enums.SystemStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2025-02-20
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_system")
public class BSystem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 系统名称
     */
    private String name;

    /**
     * SVG信息
     */
    private String svg;

    /**
     * 系统状态（0 维护中  1 正常运行 2 停止使用 ）
     */
    private SystemStatusEnum status;

    /**
     * 发布时间
     */
    private LocalDateTime pushTime;

    /**
     * 系统维护时间（截止）
     */
    private LocalDateTime maintEndTime;

    /**
     * 关联类型（0:未关联,1-卫星；2-卫星分系统,）
     */
    private ResourceRelateTypeEnum relatedType;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 描述
     */
    private String description;


    /**
     * 是否为公用
     */
    private BooleanFlagEnum pubFlag;

  /**
     * 系统代号
     */
    private String sysCode;


}
