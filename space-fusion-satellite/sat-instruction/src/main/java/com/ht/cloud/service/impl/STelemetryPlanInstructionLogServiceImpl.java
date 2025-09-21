package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.STelemetryPlanInstructionLogMapper;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.ht.cloud.service.ISTelemetryPlanInstructionLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-16
 */
@Slf4j
@Service
public class STelemetryPlanInstructionLogServiceImpl extends ServiceImpl<STelemetryPlanInstructionLogMapper, STelemetryPlanInstructionLog> implements ISTelemetryPlanInstructionLogService {
    @Autowired
    private STelemetryPlanInstructionLogMapper instructionLogMapper;

    @Override
    public List<STelemetryPlanInstructionLog> listWithInstruction(Wrapper<STelemetryPlanInstructionLog> wrapper) {
        return instructionLogMapper.listWithInstruction(wrapper);
    }
}
