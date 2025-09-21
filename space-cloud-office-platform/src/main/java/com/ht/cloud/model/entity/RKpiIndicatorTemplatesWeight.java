package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;

import com.ht.cloud.enums.KpiVersionTypeEnum;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 指标分类权重
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_kpi_indicator_templates_weight")
public class RKpiIndicatorTemplatesWeight implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属评分模板ID
     */
    private Long templateId;

    /**
     * 权重类型 0：指标分类  1： 详细指标
     */
    private KpiWeightTypeEnum weightType;

    /**
     * 权重值
     */
    private BigDecimal weightValue;

    /**
     * 关联ID
     */
    private Long refId;

    /**
     * 分类ID，weightType = 1 时有值
     */
    private Long categoryId;

    /**
     * 序号
     */
    private Integer sort;

    /**
     * 附件集合(JSON)
     */
    private String attachments;

    /**
     * 删除标记
     */
    private DeleteFlagEnum delFlag;

    /**
     * 版本类型
     */
    private KpiVersionTypeEnum versionType;

    /**
     * 源版本的主键id
     */
    private Long versionSourceId;
}
