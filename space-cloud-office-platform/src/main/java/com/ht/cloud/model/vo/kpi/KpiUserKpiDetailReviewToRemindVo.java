package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.RUserKpiDetail;
import lombok.Data;

/**
 * 分页列表
 */
@Data
public class KpiUserKpiDetailReviewToRemindVo extends RUserKpiDetail {
    /**
     * 计划名称
     */
    private String planName;

    /**
     * 计划负责人，用户ids
     */
    private String planOwnerIds;

}
