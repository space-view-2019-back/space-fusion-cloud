package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeightSnapshot;
import lombok.Data;

import java.util.List;

/**
 * 分页列表
 */
@Data
public class KpiIndicatorTemplatesWeightSnapshotVo extends RKpiIndicatorTemplatesWeightSnapshot {

    /**
     * 指标信息 List
     */
    private List<KpiIndicatorTemplatesWeightSnapshotVo> indicatorTemplatesWeightSnapshotVoList;

    /**
     * 指标对应的评价信息
     */
    private KpiUserKpiDetailIndicatorCommentVo userKpiDetailIndicatorCommentVo;
}
