package com.ht.cloud.model.vo.kpi;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.model.entity.RUserKpiDetail;
import lombok.Data;

import java.util.List;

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

    /**
     * 计划负责人，用户id List 从planOwnerIds转换
     */
    @TableField(exist = false)
    private List<Long> planOwnerIdList;

}
