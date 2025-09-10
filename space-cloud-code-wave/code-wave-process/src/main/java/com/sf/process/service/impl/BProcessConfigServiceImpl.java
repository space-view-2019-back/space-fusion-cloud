package com.sf.process.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.process.dao.mapper.BProcessConfigMapper;
import com.sf.process.model.dto.DingTalkProcessNodeDTO;
import com.sf.process.model.dto.ProcessConvertRequestDTO;
import com.sf.process.model.dto.ProcessQueryDTO;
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
}
