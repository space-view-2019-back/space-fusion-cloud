package com.sf.process.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.process.dao.mapper.BProcessConfigMapper;
import com.sf.process.model.dto.DingTalkProcessNodeDTO;
import com.sf.process.model.dto.ProcessConvertRequestDTO;
import com.sf.process.model.dto.ProcessQueryDTO;
import com.sf.process.model.dto.ProcessSaveDTO;
import com.sf.process.model.dto.ProcessUpdateDTO;
import com.sf.process.model.entity.BProcessConfig;
import com.sf.process.model.enums.DingTalkNodeTypeEnum;
import com.sf.process.model.enums.ProcessBusTypeEnum;
import com.sf.process.model.vo.ProcessConvertResponseVO;
import com.sf.process.service.IBProcessConfigService;
import com.sf.process.utils.DingTalkToBpmnConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 * 流程配置服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-08
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProcessConfigServiceImpl extends ServiceImpl<BProcessConfigMapper, BProcessConfig> implements IBProcessConfigService {

    private final DingTalkToBpmnConverter bpmnConverter;
    private final ObjectMapper objectMapper;

    @Override
    public ProcessConvertResponseVO convertDingTalkToBpmn(ProcessConvertRequestDTO request) {
        ProcessConvertResponseVO response = new ProcessConvertResponseVO();
        
        try {
            // 参数验证
            validateRequest(request);
            
            // 转换钉钉流程到BPMN XML
            String bpmnXml = bpmnConverter.convertToBpmn(request.getProcessJson());
            
            // 保存转换记录到数据库
            BProcessConfig processConfig = new BProcessConfig();
            processConfig.setBusId(request.getBusId());
            processConfig.setBusType(request.getBusType());
            processConfig.setProcessJson(objectMapper.writeValueAsString(request.getProcessJson()));
            processConfig.setConvertedXml(bpmnXml);
            processConfig.setCreateBy(request.getCreateBy());
            processConfig.setCreateAt(LocalDateTime.now());
            processConfig.setUpdateAt(LocalDateTime.now());
            processConfig.setUpdateBy(request.getCreateBy());
            
            this.save(processConfig);
            
            // 构建响应
            response.setId(processConfig.getId())
                    .setBusId(request.getBusId())
                    .setBusType(request.getBusType())
                    .setBpmnXml(bpmnXml)
                    .setSuccess(true)
                    .setMessage("转换成功");
                    
            log.info("成功转换钉钉流程，业务ID: {}, 记录ID: {}", request.getBusId(), processConfig.getId());
            
        } catch (Exception e) {
            log.error("转换钉钉流程失败", e);
            response.setSuccess(false)
                    .setMessage("转换失败：" + e.getMessage());
        }
        
        return response;
    }

    @Override
    public IPage<BProcessConfig> queryConversions(ProcessQueryDTO queryDTO) {
        // 构建分页对象
        Page<BProcessConfig> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        
        // 构建查询条件
        LambdaQueryWrapper<BProcessConfig> queryWrapper = new LambdaQueryWrapper<>();
        
        if (queryDTO.getBusId() != null) {
            queryWrapper.eq(BProcessConfig::getBusId, queryDTO.getBusId());
        }
        
        if (queryDTO.getBusType() != null) {
            queryWrapper.eq(BProcessConfig::getBusType, queryDTO.getBusType());
        }
        
        if (queryDTO.getCreateBy() != null) {
            queryWrapper.eq(BProcessConfig::getCreateBy, queryDTO.getCreateBy());
        }
        
        // 按创建时间倒序排列
        queryWrapper.orderByDesc(BProcessConfig::getCreateAt);
        
        return this.page(page, queryWrapper);
    }

    @Override
    public BProcessConfig getConversionById(Long id) {
        if (id == null) {
            throw new InvalidParamException("记录ID不能为空");
        }
        
        BProcessConfig processConfig = this.getById(id);
        if (processConfig == null) {
            throw new InvalidParamException("转换记录不存在");
        }
        
        return processConfig;
    }

    /**
     * 验证请求参数
     */
    private void validateRequest(ProcessConvertRequestDTO request) {
        if (request == null) {
            throw new InvalidParamException("请求参数不能为空");
        }
        
        if (request.getBusId() == null) {
            throw new InvalidParamException("业务ID不能为空");
        }
        
        if (request.getBusType() == null) {
            throw new InvalidParamException("业务类型不能为空");
        }
        
        if (request.getProcessJson() == null) {
            throw new InvalidParamException("流程JSON不能为空");
        }
        
        // 验证业务类型是否有效
        if (request.getBusType() == null) {
            throw new InvalidParamException("无效的业务类型");
        }
        
        // 验证JSON格式
        validateProcessJson(request.getProcessJson());
    }

    /**
     * 验证流程JSON格式
     */
    private void validateProcessJson(DingTalkProcessNodeDTO processJson) {
        DingTalkNodeTypeEnum type = processJson.getType();
        if (type == null) {
            throw new InvalidParamException("流程JSON缺少type字段");
        }
        
        String nodeId = processJson.getNodeId();
        if (!StringUtils.hasText(nodeId)) {
            throw new InvalidParamException("流程JSON缺少nodeId字段");
        }
        
        // 根节点必须是start类型
        if (DingTalkNodeTypeEnum.START != type) {
            throw new InvalidParamException("流程JSON根节点必须是start类型");
        }
    }

    @Override
    public BProcessConfig getByBusId(Long busId) {
        log.info("根据业务ID查询流程配置，业务ID：{}", busId);
        
        try {
            LambdaQueryWrapper<BProcessConfig> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BProcessConfig::getBusId, busId);
            wrapper.orderByDesc(BProcessConfig::getUpdateAt);
            
            BProcessConfig processConfig = this.getOne(wrapper);
            
            if (processConfig != null) {
                log.info("找到流程配置，配置ID：{}，业务ID：{}", processConfig.getId(), busId);
            } else {
                log.warn("未找到业务ID为{}的流程配置", busId);
            }
            
            return processConfig;
            
        } catch (Exception e) {
            log.error("查询流程配置失败，业务ID：{}", busId, e);
            throw new RuntimeException("查询流程配置失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Long saveProcess(ProcessSaveDTO saveDTO) {
        log.info("保存流程配置，业务ID：{}，流程名称：{}", saveDTO.getBusId(), saveDTO.getProcessName());
        
        try {
            // 1. 检查是否已存在相同busId的流程
            BProcessConfig existingProcess = getByBusId(saveDTO.getBusId());
            if (existingProcess != null) {
                throw new InvalidParamException("业务ID为" + saveDTO.getBusId() + "的流程配置已存在");
            }
            
            // 2. 转换钉钉流程为BPMN XML
            String bpmnXml = null;
            if (saveDTO.getProcessJson() != null) {
                bpmnXml = bpmnConverter.convertToBpmn(saveDTO.getProcessJson());
            }
            
            // 3. 创建流程配置记录
            BProcessConfig processConfig = new BProcessConfig();
            processConfig.setId(IdUtil.getSnowflakeNextId());
            processConfig.setBusId(saveDTO.getBusId());
            processConfig.setBusType(saveDTO.getBusType());
            processConfig.setProcessName(saveDTO.getProcessName());
            processConfig.setDescription(saveDTO.getDescription());
            processConfig.setPublished(Boolean.TRUE.equals(saveDTO.getPublished()));
            processConfig.setProcessJson(JSONUtil.toJsonStr(saveDTO.getProcessJson()));
            processConfig.setConvertedXml(bpmnXml);
            processConfig.setCreateBy(SpaceFusionStpUtil.getLoginId());
            processConfig.setCreateAt(LocalDateTime.now());
            processConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
            processConfig.setUpdateAt(LocalDateTime.now());
            
            // 4. 保存到数据库
            this.save(processConfig);
            
            log.info("流程配置保存成功，配置ID：{}", processConfig.getId());
            return processConfig.getId();
            
        } catch (Exception e) {
            log.error("保存流程配置失败", e);
            throw new RuntimeException("保存流程配置失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean updateProcess(ProcessUpdateDTO updateDTO) {
        log.info("更新流程配置，配置ID：{}", updateDTO.getId());
        
        try {
            // 1. 查询现有配置
            BProcessConfig existingConfig = this.getById(updateDTO.getId());
            if (existingConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + updateDTO.getId());
            }
            
            // 2. 更新字段（只更新非空字段）
            boolean needUpdate = false;
            
            if (updateDTO.getBusId() != null) {
                existingConfig.setBusId(updateDTO.getBusId());
                needUpdate = true;
            }
            
            if (updateDTO.getBusType() != null) {
                existingConfig.setBusType(updateDTO.getBusType());
                needUpdate = true;
            }
            
            if (StringUtils.hasText(updateDTO.getProcessName())) {
                existingConfig.setProcessName(updateDTO.getProcessName());
                needUpdate = true;
            }
            
            if (updateDTO.getDescription() != null) {
                existingConfig.setDescription(updateDTO.getDescription());
                needUpdate = true;
            }
            
            if (updateDTO.getPublished() != null) {
                existingConfig.setPublished(updateDTO.getPublished());
                needUpdate = true;
            }
            
            if (updateDTO.getProcessJson() != null) {
                // 重新转换BPMN XML
                String bpmnXml = bpmnConverter.convertToBpmn(updateDTO.getProcessJson());
                existingConfig.setProcessJson(JSONUtil.toJsonStr(updateDTO.getProcessJson()));
                existingConfig.setConvertedXml(bpmnXml);
                needUpdate = true;
            }
            
            if (needUpdate) {
                existingConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
                existingConfig.setUpdateAt(LocalDateTime.now());
                this.updateById(existingConfig);
                
                log.info("流程配置更新成功，配置ID：{}", updateDTO.getId());
                return true;
            } else {
                log.info("流程配置无需更新，配置ID：{}", updateDTO.getId());
                return true;
            }
            
        } catch (Exception e) {
            log.error("更新流程配置失败，配置ID：{}", updateDTO.getId(), e);
            throw new RuntimeException("更新流程配置失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean publishProcess(Long id) {
        log.info("发布流程配置，配置ID：{}", id);
        
        try {
            BProcessConfig processConfig = this.getById(id);
            if (processConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + id);
            }
            
            // 更新发布状态
            processConfig.setPublished(true);
            processConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
            processConfig.setUpdateAt(LocalDateTime.now());
            
            boolean result = this.updateById(processConfig);
            
            if (result) {
                log.info("流程配置发布成功，配置ID：{}", id);
            } else {
                log.warn("流程配置发布失败，配置ID：{}", id);
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("发布流程配置失败，配置ID：{}", id, e);
            throw new RuntimeException("发布流程配置失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean deleteProcess(Long id) {
        log.info("删除流程配置，配置ID：{}", id);
        
        try {
            BProcessConfig processConfig = this.getById(id);
            if (processConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + id);
            }
            
            // 检查是否已发布
            if (Boolean.TRUE.equals(processConfig.getPublished())) {
                throw new InvalidParamException("已发布的流程配置不能删除，请先取消发布");
            }
            
            boolean result = this.removeById(id);
            
            if (result) {
                log.info("流程配置删除成功，配置ID：{}", id);
            } else {
                log.warn("流程配置删除失败，配置ID：{}", id);
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("删除流程配置失败，配置ID：{}", id, e);
            throw new RuntimeException("删除流程配置失败: " + e.getMessage(), e);
        }
    }
}
