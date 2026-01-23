package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.enums.KpiShowCommentDataTypeSourceEnum;
import com.ht.cloud.enums.KpiShowCommentDetailTypeEnum;
import com.ht.cloud.model.entity.RUserKpiDetail;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 分页列表
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class KpiUserKpiDetailPageVo extends RUserKpiDetail {
    /**
     * 计划名称
     */
    private String planName;

    /**
     * 考核期，例如：2024年第2季度
     */
    private String period;

    /**
     * 评估开始时间
     */
    private LocalDate commentStartDate;

    /**
     * 评估结束时间
     */
    private LocalDate commentEndDate;

    /**
     * 最终评分
     */
    private Integer userKpiScore;

    /**
     * 最终评级
     */
    private String userKpiLevel;

    /**
     * 数据来源：NORMAL-正常考核，IMPORT-人事导入
     */
    private KpiShowCommentDataTypeSourceEnum dataSourceType;

    /**
     * 是否有详情：1-有，0-无
     */
    private KpiShowCommentDetailTypeEnum hasDetail;

    /**
     * 父级是否已评价
     */
    private Boolean parentIsComment = false;

    /**
     * 父级已评价的详情ID
     */
    private Long parentIsCommentUserKpiDetailId;
}
