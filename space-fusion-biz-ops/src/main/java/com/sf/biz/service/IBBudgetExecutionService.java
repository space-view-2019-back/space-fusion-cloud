package com.sf.biz.service;

import com.sf.biz.model.dto.budget.BudgetExecutionQueryDTO;
import com.sf.biz.model.vo.budget.BudgetExecutionVO;

/**
 * <p>
 * 预算执行跟踪 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
public interface IBBudgetExecutionService {

    /**
     * 预算执行跟踪列表（不分页）
     *
     * @param dto 查询参数（项目类型，可空=全部）
     * @return 汇总卡片数据 + 明细行
     */
    BudgetExecutionVO list(BudgetExecutionQueryDTO dto);

}
