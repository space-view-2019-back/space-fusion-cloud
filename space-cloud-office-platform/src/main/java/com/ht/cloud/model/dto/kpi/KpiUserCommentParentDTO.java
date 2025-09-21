package com.ht.cloud.model.dto.kpi;

import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiUserCommentParentDTO {

    /**
     * 明细记录ID
     */
    @NotNull(message = "明细记录ID不能为空")
    private Long id;

    /**
     * 评语
     */
    @NotBlank(message = "评语不能为空")
    @Size(max = 1000, message = "评语长度不能超过1000个字符")
    private String comment;

    /**
     * 附件列表List
     */
    private List<String> attachmentList;

    /**
     * 评分状态 只能传 1: 草稿 或 2: 已评估
     */
    @NotNull(message = "评分状态不能为空")
    private KpiUserKpiDetailStatusEnum status;

    /**
     * 分数
     */
    @NotNull(message = "分数不能为空")
    private Integer score;


} 