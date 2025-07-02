package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.RUserKpiDetail;
import lombok.Data;

import java.util.List;

/**
 * 分页列表
 */
@Data
public class KpiCommentUserKpiDetailVo extends RUserKpiDetail {
    /**
     * 已提交评估（历史的都是已提交的）
     * 指标权重快照列表
     */
//    private List<KpiIndicatorTemplatesWeightSnapshotVo> indicatorTemplatesWeightSnapshotList;
}
