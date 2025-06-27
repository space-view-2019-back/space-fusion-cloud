package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import lombok.Data;

import java.util.List;

/**
 * 分页列表
 */
@Data
public class KpiIndicatorTemplatePageVo extends BKpiIndicatorTemplate {
    /**
     * 指标权重列表
     */
    private List<KpiIndicatorTemplatesWeightVo> indicatorTemplatesWeightVoList;

}
