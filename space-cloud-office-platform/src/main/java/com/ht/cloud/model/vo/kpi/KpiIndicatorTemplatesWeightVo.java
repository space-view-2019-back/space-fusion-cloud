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

    /**
     * 分值范围下限，默认0
     */
    private Integer scoreMin;

    /**
     * 分值范围上限，默认100
     */
    private Integer scoreMax;


    /**
     * 只有详情才有
     * 只有草稿数据列表才有
     * 指标对应的评价信息
     */
    private KpiUserKpiDetailIndicatorCommentVo userKpiDetailIndicatorCommentVo;

}
