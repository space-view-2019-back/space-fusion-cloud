package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.BUserKpi;
import lombok.Data;

/**
 * 分页列表
 */
@Data
public class KpiUserKpiAllReportPageVo extends BUserKpi {

    /**
     * 计划id
     */
    private Long planId;

    /**
     * 计划名称
     */
    private String planName;

    /**
     * 考核期
     */
    private String planPeriod;
}
