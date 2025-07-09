package com.ht.cloud.model.vo.kpi;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 分页列表
 */
@Data
public class KpiReportPlanPageVo {

    private long total;
    private long size;
    private long current;

    private  KpiReportPlanExaminePlanVo examinePlanVo;

    private List<Map<String, Object>> titleList;

    private List<Map<String, Object>> detailList;
}
