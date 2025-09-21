package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BParamConditionMapper;
import com.ht.cloud.model.entity.BParamCondition;
import com.ht.cloud.service.IBParamConditionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wang
 * @since 2023-03-28
 */
@Service
public class BParamConditionServiceImpl extends ServiceImpl<BParamConditionMapper, BParamCondition> implements IBParamConditionService {

    @Autowired
    private BParamConditionMapper paramConditionMapper;

    @Override
    public List<BParamCondition> getParamConditionList(Long conditionId, Long userId) {
        return getParamConditionList(conditionId, null, userId);
    }

    @Override
    public List<BParamCondition> getParamConditionList(Long conditionId, Long satelliteId, Long userId) {
        // Set<Long> assignIdSet = loginUser.getRoleIds();
        // assignIdSet.add(loginUser.getId());
        // return paramConditionMapper.getParamConditionList(conditionId,satelliteId, assignIdSet);
        return null;
    }
}
