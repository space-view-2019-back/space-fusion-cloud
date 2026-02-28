package com.sf.quality.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.quality.dao.mapper.BWaveProcessPlanNodeJoinDefaultValueMapper;
import com.sf.quality.model.entity.BWaveProcessPlanNodeJoinDefaultValue;
import com.sf.quality.service.IBWaveProcessPlanNodeJoinDefaultValueService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 流程策划节点关联默认值配置Service实现
 * </p>
 *
 * @author system
 * @since 2025-01-09
 */
@Slf4j
@Service
public class BWaveProcessPlanNodeJoinDefaultValueServiceImpl
        extends ServiceImpl<BWaveProcessPlanNodeJoinDefaultValueMapper, BWaveProcessPlanNodeJoinDefaultValue>
        implements IBWaveProcessPlanNodeJoinDefaultValueService {

    @Override
    public List<BWaveProcessPlanNodeJoinDefaultValue> getByNodeJoinId(Long nodeJoinId) {
        LambdaQueryWrapper<BWaveProcessPlanNodeJoinDefaultValue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BWaveProcessPlanNodeJoinDefaultValue::getProcessPlanNodeJoinId, nodeJoinId);
        return this.list(wrapper);
    }

    @Override
    public List<BWaveProcessPlanNodeJoinDefaultValue> getByVersionId(Long versionId) {
        LambdaQueryWrapper<BWaveProcessPlanNodeJoinDefaultValue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BWaveProcessPlanNodeJoinDefaultValue::getProcessPlanVersionId, versionId);
        return this.list(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByVersionId(Long versionId) {
        LambdaQueryWrapper<BWaveProcessPlanNodeJoinDefaultValue> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BWaveProcessPlanNodeJoinDefaultValue::getProcessPlanVersionId, versionId);
        return this.remove(wrapper);
    }
}
