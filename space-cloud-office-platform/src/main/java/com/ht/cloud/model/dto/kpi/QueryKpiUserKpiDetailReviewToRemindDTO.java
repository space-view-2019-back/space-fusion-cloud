package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import lombok.Data;

import java.util.List;

@Data
public class QueryKpiUserKpiDetailReviewToRemindDTO {
    /**
     * 状态List
     */
    private List<KpiUserKpiDetailStatusEnum> statusList;
} 