package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.KpiScoreCalcTypeEnum;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.EnableStatusEnum;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiIndicatorTemplateDTO {

    private Long id;

    /**
     * 模板名称，例如：服务满意度
     */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 50, message = "模板名称长度不能超过50个字符")
    private String name;

    /**
     * 计分方式：0~3
     */
    @NotNull(message = "计分方式不能为空")
    private KpiScoreCalcTypeEnum scoringMethod;

    /**
     * 指标权重
     */
    private boolean indicatorWeight;

    /**
     * 所有分类权重之
     */
    private boolean categoryWeight;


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
     * 换算系数
     */
    @Min(value = 0, message = "换算系数必须大于0")
    @Max(value = 1, message = "换算系数必须小于1")
    private BigDecimal conversionFactor;

    @NotEmpty(message = "指标分类不能为空")
    private List<KpiIndicatorTemplateWeightDTO> weightList;

    /**
     *  用户ID
     */
    private Long userId;

    public List<RKpiIndicatorTemplatesWeight> transWeightList() {
        List<RKpiIndicatorTemplatesWeight> result = new java.util.ArrayList<>();
        weightList.stream().filter(item-> DeleteFlagEnum.NORMAL.equals(item.getDelFlag())).forEach(categoryWeight->{
            if(ObjectUtil.isNull(categoryWeight.getId())){
                categoryWeight.setId(IdUtil.getSnowflakeNextId());
            }
            // 添加指标分类
            RKpiIndicatorTemplatesWeight category = new RKpiIndicatorTemplatesWeight();
            category.setWeightType(KpiWeightTypeEnum.INDICATOR_CATEGORY);
            category.setWeightValue(BigDecimal.valueOf(categoryWeight.getWeight()));
            category.setRefId(categoryWeight.getRefId());
            category.setTemplateId(this.id);
            category.setId(categoryWeight.getId());
            result.add(category);
            categoryWeight.getDetailList().stream().filter(item-> DeleteFlagEnum.NORMAL.equals(item.getDelFlag())).forEach(detailWeight->{
                if(ObjectUtil.isNull(detailWeight.getId())){
                    detailWeight.setId(IdUtil.getSnowflakeNextId());
                }
                // 添加详细指标
                RKpiIndicatorTemplatesWeight detail = new RKpiIndicatorTemplatesWeight();
                detail.setWeightType(KpiWeightTypeEnum.INDICATOR_DETAIL);
                detail.setWeightValue(BigDecimal.valueOf(detailWeight.getWeight()));
                detail.setRefId(detailWeight.getRefId());
                detail.setTemplateId(this.id);
                detail.setId(detailWeight.getId());
                detail.setCategoryId(category.getId());
                result.add(detail);
            });
        });
        return result;
    }

    public BKpiIndicatorTemplate transEntity() {
        BKpiIndicatorTemplate entity = new BKpiIndicatorTemplate();
        if(ObjectUtil.isNull(this.id)){
            this.id = IdUtil.getSnowflakeNextId();
            // 设置创建人，通常从当前用户中获取
            entity.setCreatedBy(this.userId);
            // 设置创建时间
            entity.setCreatedAt(LocalDateTime.now());
        } else {
            entity.setUpdatedBy(this.userId);
            entity.setUpdatedAt(LocalDateTime.now());
        }
        entity.setId(this.id);
        entity.setName(this.name);
        entity.setScoringMethod(this.scoringMethod);
        entity.setIndicatorWeight(this.indicatorWeight);
        entity.setCategoryWeight(this.categoryWeight);
        entity.setIndicatorWeightMustBe100(this.indicatorWeightMustBe100);
        entity.setCategoryWeightMustBe100(this.categoryWeightMustBe100);
        entity.setPerCategoryWeightMustBe100(this.perCategoryWeightMustBe100);
        entity.setConversionFactor(this.conversionFactor);
        // 设置默认值
        entity.setDelFlag(DeleteFlagEnum.NORMAL);
        entity.setStatus(EnableStatusEnum.ENABLE);
        return entity;
    }

    /**
     * 校验分类
     */
    public void validateCategory() {
        if (CollectionUtil.isEmpty(weightList)) {
            throw new InvalidParamException("指标分类不能为空");
        }
        weightList.forEach(categoryWeight -> {
            List<KpiIndicatorTemplateWeightDTO> detailList = categoryWeight.getDetailList();
            if (CollectionUtil.isEmpty(detailList)) {
                throw new InvalidParamException("指标分类下的指标不能为空");
            }
        });
    }
}