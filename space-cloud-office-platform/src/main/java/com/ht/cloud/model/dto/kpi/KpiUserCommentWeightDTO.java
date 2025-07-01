package com.ht.cloud.model.dto.kpi;

import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.sf.core.exception.InvalidParamException;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiUserCommentWeightDTO {

    /**
     * 指标id
     */
    private Long id;

    /**
     * 指标分类权重id
     */
    @NotNull(message = "指标分类权重id")
    private Long templatesWeightId;

    /**
     * 评分
     */
    private BigDecimal score;

    /**
     * 附件列表List
     */
    private List<String> attachmentList;


    /**
     * 评语
     */
    private String completeDescription;

    /**
     * 权重类型 0：指标分类  1： 详细指标
     */
    @NotNull(message = "权重类型不能为空")
    private KpiWeightTypeEnum weightType;


    /**
     * 校验
     */
    public void valid() {
        if (KpiWeightTypeEnum.INDICATOR_DETAIL.equals(weightType)) {
            if (score == null) {
                throw new InvalidParamException("详细指标评分不能为空");
            }
            if (score.compareTo(BigDecimal.ZERO) < 0) {
                throw new InvalidParamException("详细指标评分不能小于0");
            }
        }
    }
} 