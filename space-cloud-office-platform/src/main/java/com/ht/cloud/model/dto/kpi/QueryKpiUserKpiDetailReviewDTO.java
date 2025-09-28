package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.sf.core.exception.InvalidParamException;
import lombok.Data;

import java.util.List;

@Data
public class QueryKpiUserKpiDetailReviewDTO extends Page<Object> {
    /**
     * 用户id
     */
    private Long userId;

    /**
     * 状态List
     */
    private List<KpiUserKpiDetailStatusEnum> statusList;
} 