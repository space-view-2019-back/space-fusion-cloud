package com.ht.cloud.model.dto.kpi;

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
    @NotNull(message = "评分不能为空")
    @Min(value = 0, message = "评分不能小于0")
    private BigDecimal score;

    /**
     * 附件列表List
     */
    private List<String> attachmentList;


    /**
     * 评语
     */
    @NotBlank(message = "评语不能为空")
    @Size(max = 1000, message = "评语长度不能超过1000个字符")
    private String completeDescription;
} 