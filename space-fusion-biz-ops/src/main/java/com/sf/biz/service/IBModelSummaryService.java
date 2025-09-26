package com.sf.biz.service;

import com.sf.biz.model.entity.BModelSummary;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;

/**
 * <p>
 * 型号金额汇总表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-18
 */
public interface IBModelSummaryService extends IService<BModelSummary> {

    /**
     * 计算并更新型号的计划确认收入金额
     *
     * @param modelId 型号ID
     * @param loginUserId 当前登录用户ID
     * @return 更新后的汇总信息
     */
    BModelSummary calculateAndUpdatePlannedRevenue(Long modelId, Long loginUserId);

    /**
     * 根据型号ID获取汇总信息
     *
     * @param modelId 型号ID
     * @return 汇总信息，如果不存在则返回null
     */
    BModelSummary getByModelId(Long modelId);
}
