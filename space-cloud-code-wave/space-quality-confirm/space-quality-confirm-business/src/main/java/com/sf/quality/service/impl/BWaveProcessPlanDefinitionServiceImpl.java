package com.sf.quality.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.quality.dao.mapper.BWaveProcessPlanDefinitionMapper;
import com.sf.quality.model.dto.processPlan.ProcessPlanDefinitionCreateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanDefinitionUpdateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.quality.model.entity.BWaveProcessPlanDefinition;
import com.sf.quality.model.vo.ProcessPlanDefinitionVO;
import com.sf.quality.model.vo.ProcessPlanVersionVO;
import com.sf.quality.service.IBWaveProcessPlanDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *  流程策划定义服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BWaveProcessPlanDefinitionServiceImpl extends ServiceImpl<BWaveProcessPlanDefinitionMapper, BWaveProcessPlanDefinition> implements IBWaveProcessPlanDefinitionService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProcessPlanDefinition(ProcessPlanDefinitionCreateDTO createDTO) {
        log.info("创建流程策划定义，名称：{}，型号ID：{}", createDTO.getName(), createDTO.getModelId());

        // 创建流程策划定义
        BWaveProcessPlanDefinition processPlanDefinition = new BWaveProcessPlanDefinition();
        processPlanDefinition.setModelId(createDTO.getModelId());
        processPlanDefinition.setName(createDTO.getName());
        processPlanDefinition.setDescription(createDTO.getDescription());
        processPlanDefinition.setCreateBy(SpaceFusionStpUtil.getLoginId());
        processPlanDefinition.setCreateAt(LocalDateTime.now());
        processPlanDefinition.setUpdateAt(LocalDateTime.now());
        processPlanDefinition.setUpdateBy(SpaceFusionStpUtil.getLoginId());

        boolean result = this.save(processPlanDefinition);
        if (!result) {
            throw new InvalidParamException("创建流程策划定义失败");
        }

        log.info("流程策划定义创建成功，ID：{}", processPlanDefinition.getId());
        return processPlanDefinition.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateProcessPlanDefinition(ProcessPlanDefinitionUpdateDTO updateDTO) {
        log.info("更新流程策划定义，ID：{}，型号ID：{}", updateDTO.getId(), updateDTO.getModelId());

        BWaveProcessPlanDefinition existing = this.getById(updateDTO.getId());
        if (existing == null) {
            throw new InvalidParamException("流程策划定义不存在，ID：" + updateDTO.getId());
        }
        existing.setModelId(updateDTO.getModelId());
        existing.setName(updateDTO.getName());
        existing.setDescription(updateDTO.getDescription());
        existing.setUpdateBy(SpaceFusionStpUtil.getLoginId());
        existing.setUpdateAt(LocalDateTime.now());
        boolean result = this.updateById(existing);
        if (!result) {
            throw new InvalidParamException("更新流程策划定义失败");
        }
        return true;
    }

    @Override
    public IPage<ProcessPlanDefinitionVO> queryProcessPlanDefinitions(ProcessPlanQueryDTO queryDTO) {
        Page<ProcessPlanDefinitionVO> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        return baseMapper.queryProcessPlanDefinitions(page, queryDTO);
    }

    @Override
    public ProcessPlanDefinitionVO getProcessPlanDefinitionDetail(Long id) {
        return baseMapper.getProcessPlanDefinitionDetail(id);
    }

    @Override
    public List<ProcessPlanVersionVO> getProcessPlanVersions(Long processPlanDefinitionId) {
        return baseMapper.getProcessPlanVersions(processPlanDefinitionId);
    }

    @Override
    public ProcessPlanVersionVO getLatestPublishedVersion(Long processPlanDefinitionId) {
        return baseMapper.getLatestPublishedVersion(processPlanDefinitionId);
    }
}