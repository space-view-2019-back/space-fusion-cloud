package com.sf.biz.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.dto.budget.SaveBudgetConfigDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.sf.biz.dao.mapper.BBudgetConfigMapper;
import com.sf.biz.model.enums.BudgetTypeEnum;
import com.sf.biz.service.IBBudgetConfigService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-11-14
 */
@Service
public class BBudgetConfigServiceImpl extends ServiceImpl<BBudgetConfigMapper, BBudgetConfig> implements IBBudgetConfigService {

    @Autowired
    private BBudgetConfigMapper budgetConfigMapper;


    @Override
    public Integer calcSort(SaveBudgetConfigDTO dto) {
        Integer sort = budgetConfigMapper.calcSort(dto);
        return ObjectUtil.isNotNull(sort) ? sort + 1 : 1;
    }


    @Override
    public Set<Long> allDictId(BudgetTypeEnum dictType) {
        return lambdaQuery().eq(BBudgetConfig::getBudgetType,dictType).select(BBudgetConfig::getId).list().stream().map(BBudgetConfig::getId).collect(Collectors.toSet());
    }

    @Override
    public void updateLevelSort(BBudgetConfig swapEntity, Integer oldSort, boolean hasTopNode, boolean moveUp) {
        budgetConfigMapper.updateLevelSort(swapEntity, oldSort, hasTopNode, moveUp);
    }

}
