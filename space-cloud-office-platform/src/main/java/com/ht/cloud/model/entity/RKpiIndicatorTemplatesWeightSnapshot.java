package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;

import com.ht.cloud.enums.KpiWeightTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 指标分类权重(快照表)
 * </p>
 *
 * @author Wh
 * @since 2025-06-29
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_kpi_indicator_templates_weight_snapshot")
public class RKpiIndicatorTemplatesWeightSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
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
     * 附件集合(JSON)
     */
    private String attachments;

    /**
     * 删除标记
     */
    private Integer delFlag;

    /**
     * 分类ID，weightType = 1 时有值
     */
    private Long categoryId;

    /**
     * 序号
     */
    private Integer sort;

    /**
     * 原指标名称
     */
    private String busWeightName;

    /**
     * 原指标描述
     */
    private String busWeightDescription;

    /**
     * 用户绩效考核详情表id
     */
    private Long busUserKpiDetailId;

    /**
     * 用户绩效考核详情指标评分表id
     */
    private Long busUserKpiDetailIndicatorCommentId;

    /**
     * 用户绩效考核表id
     */
    private Long busUserKpiId;

    /**
     * 快照表独立主键id
     */
    @TableId(value = "snapshot_table_id", type = IdType.ASSIGN_ID)
    private Long snapshotTableId;
}
