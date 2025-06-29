package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.BExamPaper;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页列表
 */
@Data
public class KpiExaminePlanPageVo extends BKpiExaminePlan {

    /**
     * 流程List
     */
    private List<KpiExaminePlanPageProcessVo> processList;

    /**
     * 范围List
     */
    private List<KpiExaminePlanPageRangeVo> rangeList;
}
