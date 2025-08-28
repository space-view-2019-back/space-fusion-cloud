package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BParamCondition;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wang
 * @since 2023-03-28
 */
public interface IBParamConditionService extends IService<BParamCondition> {

    List<BParamCondition> getParamConditionList(Long conditionId, Long userId);

    List<BParamCondition> getParamConditionList(Long conditionId, Long satelliteId, Long userId);
}
