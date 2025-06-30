package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import lombok.Data;

import java.util.List;

/**
 * 分页列表
 */
@Data
public class KpiIndicatorTemplatesWeightVo extends RKpiIndicatorTemplatesWeight {
    /**
     * 指标权重列表
     */
    private List<KpiIndicatorTemplatesWeightVo> indicatorTemplatesWeightVoList;

    /**
     * 名字
     */
    private String name;

    /**
     * 说明
     */
    private String description;

}
