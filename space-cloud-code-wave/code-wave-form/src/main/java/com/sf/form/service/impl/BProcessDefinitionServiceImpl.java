package com.sf.form.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.BProcessDefinitionMapper;
import com.sf.form.model.dto.ProcessDefinitionCreateDTO;
import com.sf.form.model.dto.ProcessVersionQueryDTO;
import com.sf.form.model.dto.QueryProcessDefinitionDetailByBusDTO;
import com.sf.form.model.entity.BProcessDefinition;
import com.sf.form.model.vo.ProcessDefinitionVO;
import com.sf.form.model.vo.ProcessVersionVO;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.form.service.IBProcessDefinitionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 流程定义表，存储流程的基本定义信息 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProcessDefinitionServiceImpl extends ServiceImpl<BProcessDefinitionMapper, BProcessDefinition> implements IBProcessDefinitionService {


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProcessDefinition(ProcessDefinitionCreateDTO createDTO) {
        log.info("创建流程定义，业务ID：{}，业务类型：{}", createDTO.getBusId(), createDTO.getBusType());
        
        // 检查是否已存在相同业务ID和业务类型的流程定义
        BProcessDefinition existing = getByBusIdAndType(createDTO.getBusId(), createDTO.getBusType().getType());
        if (existing != null) {
            throw new InvalidParamException("该业务已存在流程定义，业务ID：" + createDTO.getBusId() + "，业务类型：" + createDTO.getBusType());
        }
        
        // 创建流程定义
        BProcessDefinition processDefinition = new BProcessDefinition();
        processDefinition.setBusId(createDTO.getBusId());
        processDefinition.setBusType(createDTO.getBusType().getType());
        processDefinition.setCreateBy(SpaceFusionStpUtil.getLoginId());
        processDefinition.setCreateAt(LocalDateTime.now());
        processDefinition.setIsActive(true);
        
        boolean result = this.save(processDefinition);
        if (!result) {
            throw new InvalidParamException("创建流程定义失败");
        }
        
        log.info("流程定义创建成功，ID：{}", processDefinition.getId());
        return processDefinition.getId();
    }

    @Override
    public BProcessDefinition getByBusIdAndType(Long busId, Integer busType) {
        LambdaQueryWrapper<BProcessDefinition> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BProcessDefinition::getBusId, busId)
               .eq(BProcessDefinition::getBusType, busType)
               .eq(BProcessDefinition::getIsActive, true);
        return this.getOne(wrapper);
    }

    @Override
    public IPage<ProcessDefinitionVO> queryProcessDefinitions(ProcessVersionQueryDTO queryDTO) {
        Page<ProcessDefinitionVO> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        return baseMapper.queryProcessDefinitions(page, queryDTO);
    }

    @Override
    public ProcessDefinitionVO getProcessDefinitionDetail(Long id) {
        return baseMapper.getProcessDefinitionDetail(id);
    }

    @Override
    public List<ProcessVersionVO> getProcessVersions(Long processDefinitionId) {
        return baseMapper.getProcessVersions(processDefinitionId);
    }

    @Override
    public ProcessVersionVO getLatestPublishedVersion(Long processDefinitionId) {
        return baseMapper.getLatestPublishedVersion(processDefinitionId);
    }

    @Override
    public ProcessConfigInfo getProcessConfigByBusIdAndType(Long busId, Integer busType) {
        log.info("根据业务ID和业务类型获取流程配置，业务ID：{}，业务类型：{}", busId, busType);
        
        // 1. 根据busId和busType获取流程定义
        BProcessDefinition processDefinition = getByBusIdAndType(busId, busType);
        if (processDefinition == null) {
            log.warn("未找到对应的流程定义，业务ID：{}，业务类型：{}", busId, busType);
            return null;
        }
        
        // 2. 获取最新已发布版本
        ProcessVersionVO latestPublishedVersion = getLatestPublishedVersion(processDefinition.getId());
        
        // 3. 构建流程配置信息
        ProcessConfigInfo configInfo = new ProcessConfigInfo();
        configInfo.setProcessDefinition(processDefinition);
        configInfo.setLatestPublishedVersion(latestPublishedVersion);
        configInfo.setHasPublishedVersion(latestPublishedVersion != null);
        
        // 4. 生成流程定义键
        String processDefinitionKey = "process_" + busId + "_" + busType;
        configInfo.setProcessDefinitionKey(processDefinitionKey);
        
        // 5. 如果有已发布版本，设置BPMN XML和流程JSON
        if (latestPublishedVersion != null) {
            configInfo.setBpmnXml(latestPublishedVersion.getConvertedXml());
            configInfo.setProcessJson(latestPublishedVersion.getProcessJson());
        }
        
        log.info("获取流程配置成功，流程定义ID：{}，是否有已发布版本：{}", 
                processDefinition.getId(), configInfo.getHasPublishedVersion());
        
        return configInfo;
    }

    @Override
    public BProcessDefinition getProcessDefinitionDetailByBus(QueryProcessDefinitionDetailByBusDTO dto) {
        return this.lambdaQuery().eq(BProcessDefinition::getBusId, dto.getBusId()).eq(BProcessDefinition::getBusType, dto.getBusType()).one();
    }
}
