package com.sf.biz.service;

import com.sf.biz.model.dto.budget.SaveBudgetConfigDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.enums.BudgetTypeEnum;
import jakarta.validation.Valid;

import java.util.Set;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-11-14
 */
public interface IBBudgetConfigService extends IService<BBudgetConfig> {

    Integer calcSort(@Valid SaveBudgetConfigDTO dto);

    Set<Long> allDictId(BudgetTypeEnum dictType);

    void updateLevelSort(BBudgetConfig swapEntity, Integer oldSort, boolean hasTopNode, boolean moveUp);
}
