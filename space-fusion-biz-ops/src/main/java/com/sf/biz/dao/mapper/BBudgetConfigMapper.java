package com.sf.biz.dao.mapper;

import com.sf.biz.model.dto.budget.SaveBudgetConfigDTO;
import com.sf.biz.model.entity.BBudgetConfig;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import feign.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-11-14
 */
public interface BBudgetConfigMapper extends BaseMapper<BBudgetConfig> {

    Integer calcSort(SaveBudgetConfigDTO dto);


    void updateLevelSort(@Param("swapEntity") BBudgetConfig swapEntity, @Param("oldSort") Integer oldSort, @Param("hasTopNode") boolean hasTopNode, @Param("moveUp") boolean moveUp);


}
