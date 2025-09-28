package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import lombok.Data;

import java.util.List;

@Data
public class QueryKpiUserKpiDetailUserConfirmDTO extends Page<Object> {
    /**
     * 用户id
     */
    private Long userId;

    /**
     * 状态
     */
    private KpiUserKpiDetailStatusEnum status;
} 