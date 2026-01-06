package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.ht.cloud.enums.KpiScoreCalcTypeEnum;
import com.ht.cloud.enums.KpiVersionTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.EnableStatusEnum;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 指标模板表
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_kpi_indicator_template")
public class BKpiIndicatorTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 指标权重
     */
    private boolean indicatorWeight;

    /**
     * 所有分类权重之
     */
    private boolean categoryWeight;

    /**
     * 计分方式
     */
    private KpiScoreCalcTypeEnum scoringMethod;

    /**
     * 指标权重总和
     */
    private BigDecimal totalIndicatorWeight;

    /**
     * 指标权重之和为100%
     */
    private boolean indicatorWeightMustBe100;

    /**
     * 所有分类权重之和为100%
     */
    private boolean categoryWeightMustBe100;

    /**
     * 每个分类下的指标权重之和为100%
     */
    private boolean perCategoryWeightMustBe100;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 换算系数
     */
    private BigDecimal conversionFactor;

    /**
     * 删除标记
     */
    private DeleteFlagEnum delFlag;

    /**
     * 禁用/启用
     */
    private EnableStatusEnum status;

    /**
     * 版本类型
     */
    private KpiVersionTypeEnum versionType;

    /**
     * 源版本的主键id
     */
    private Long versionSourceId;

    /**
     * 所有分类权重之
     */
    private String hrId;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 更新人
     */
    private Long updatedBy;

}
