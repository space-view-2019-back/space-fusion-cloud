package com.ht.cloud.model.vo.kpi;

import lombok.Data;

import java.util.List;

/**
 * 分页列表
 */
@Data
public class KpiCommentVo {

    /**
     * 用户基础信息
     */
    private KpiCommentUserDetailVo userDetailVo;

    /**
     * 考核计划信息
     */
    private KpiCommentExaminePlanVo examinePlanVo;

    /**
     * 用户考核总评信息
     */
    private KpiCommentUserKpiVo userKpiVo;

    /**
     * 当前考核指标信息
     */
    private KpiCommentUserKpiDetailVo userKpiDetailVo;

    /**
     * 考核指标历史信息
     */
    List<KpiCommentUserKpiDetailVo> userKpiDetailHistoryVoList;

    /**
     * 未提交评估
     * 指标权重列表
     */
    private List<KpiIndicatorTemplatesWeightVo> indicatorTemplatesWeightVoList;

    /**
     * 已提交评估
     * 指标权重快照列表
     */
//    private List<KpiIndicatorTemplatesWeightSnapshotVo> indicatorTemplatesWeightSnapshotList;

//    private List<KpiIndicatorTemplatesWeightVo> indicatorTemplatesWeightSnapshotList;

    /**
     * 行转列结构的评分表
     */
    private ScoreTableVoByPerson scoreTableVoByPerson;
}
