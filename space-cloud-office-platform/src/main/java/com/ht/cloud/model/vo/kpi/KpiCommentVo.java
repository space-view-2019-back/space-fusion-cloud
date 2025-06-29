package com.ht.cloud.model.vo.kpi;

import lombok.Data;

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
     * 考核指标信息
     */
    private KpiCommentUserKpiDetailVo userKpiDetailVo;
}
