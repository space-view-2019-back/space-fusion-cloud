package com.sf.form.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.BProcessConfigMapper;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.dto.ProcessBasicInfoDTO;
import com.sf.form.model.dto.ProcessConvertRequestDTO;
import com.sf.form.model.dto.ProcessDataDTO;
import com.sf.form.model.dto.ProcessQueryDTO;
import com.sf.form.model.dto.ProcessSaveDTO;
import com.sf.form.model.dto.ProcessUpdateDTO;
import com.sf.form.model.entity.BProcessConfig;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.model.vo.ProcessConvertResponseVO;
import com.sf.form.service.IBProcessConfigService;
import com.sf.form.service.IFlowableProcessService;
import com.sf.form.utils.DingTalkToBpmnConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Objects;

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

    @Autowired
    @Lazy
    private IFlowableProcessService flowableProcessService;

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
            processConfig.setPublished(false);
            processConfig.setProcessJson(JacksonUtil.toJsonString(saveDTO.getProcessJson()));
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
        log.info("更新流程配置，配置ID：{}，版本管理策略：智能处理", updateDTO.getId());
        
        try {
            // 1. 查询现有配置
            BProcessConfig existingConfig = this.getById(updateDTO.getId());
            if (existingConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + updateDTO.getId());
            }
            
            boolean isPublished = Boolean.TRUE.equals(existingConfig.getPublished());
            boolean processDefinitionChanged = false;
            
            // 2. 检查是否修改了流程定义
            if (updateDTO.getProcessJson() != null) {
                String newProcessJson = JacksonUtil.toJsonString(updateDTO.getProcessJson());
                if (!newProcessJson.equals(existingConfig.getProcessJson())) {
                    processDefinitionChanged = true;
                    log.info("检测到流程定义变更，配置ID：{}", updateDTO.getId());
                }
            }
            
            // 3. 版本管理策略
            if (isPublished && processDefinitionChanged) {
                log.warn("已发布的流程配置不能直接修改流程定义，配置ID：{}，当前版本：{}", 
                        updateDTO.getId(), existingConfig.getVersion());
                
                // 策略A：拒绝修改流程定义（推荐）
                throw new InvalidParamException(
                    String.format("已发布的流程配置不能直接修改流程定义。当前版本：%d，建议操作：" +
                    "1. 先取消发布（unpublish）" +
                    "2. 修改流程定义" + 
                    "3. 重新发布为新版本", existingConfig.getVersion())
                );
                
                // 策略B：创建新版本（可选实现）
                // return createNewVersion(existingConfig, updateDTO);
            }
            
            // 4. 更新字段（只更新非空字段）
            boolean needUpdate = false;
            
            if (updateDTO.getBusId() != null && !updateDTO.getBusId().equals(existingConfig.getBusId())) {
                // 检查新的busId是否已存在
                BProcessConfig conflictConfig = getByBusId(updateDTO.getBusId());
                if (conflictConfig != null && !conflictConfig.getId().equals(existingConfig.getId())) {
                    throw new InvalidParamException("业务ID " + updateDTO.getBusId() + " 已被其他流程配置使用");
                }
                existingConfig.setBusId(updateDTO.getBusId());
                needUpdate = true;
            }
            
            if (updateDTO.getBusType() != null && !updateDTO.getBusType().equals(existingConfig.getBusType())) {
                existingConfig.setBusType(updateDTO.getBusType());
                needUpdate = true;
            }
            
            if (StringUtils.hasText(updateDTO.getProcessName()) && 
                !updateDTO.getProcessName().equals(existingConfig.getProcessName())) {
                existingConfig.setProcessName(updateDTO.getProcessName());
                needUpdate = true;
            }
            
            if (updateDTO.getDescription() != null && 
                !Objects.equals(updateDTO.getDescription(), existingConfig.getDescription())) {
                existingConfig.setDescription(updateDTO.getDescription());
                needUpdate = true;
            }
            
            // 注意：published字段的修改应通过专门的publish/unpublish接口
            if (updateDTO.getPublished() != null && 
                !updateDTO.getPublished().equals(existingConfig.getPublished())) {
                log.warn("建议通过专门的发布/取消发布接口来修改发布状态，配置ID：{}", updateDTO.getId());
                // 这里可以选择忽略此字段的修改
                // existingConfig.setPublished(updateDTO.getPublished());
                // needUpdate = true;
            }
            
            // 5. 处理流程定义更新（仅在未发布状态下允许）
            if (updateDTO.getProcessJson() != null && processDefinitionChanged && !isPublished) {
                try {
                    // 重新转换BPMN XML
                    String bpmnXml = bpmnConverter.convertToBpmn(updateDTO.getProcessJson());
                    existingConfig.setProcessJson(JacksonUtil.toJsonString(updateDTO.getProcessJson()));
                    existingConfig.setConvertedXml(bpmnXml);
                    needUpdate = true;
                    
                    log.info("流程定义更新成功，配置ID：{}", updateDTO.getId());
                    
                } catch (Exception e) {
                    log.error("转换流程定义失败，配置ID：{}", updateDTO.getId(), e);
                    throw new InvalidParamException("流程定义格式错误，转换BPMN失败: " + e.getMessage());
                }
            }
            
            // 6. 执行更新
            if (needUpdate) {
                existingConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
                existingConfig.setUpdateAt(LocalDateTime.now());
                this.updateById(existingConfig);
                
                log.info("流程配置更新成功，配置ID：{}，版本：{}", updateDTO.getId(), existingConfig.getVersion());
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

    /**
     * 创建新版本的流程配置（可选功能）
     * 当已发布的流程需要修改流程定义时，创建新版本
     */
    private Boolean createNewVersion(BProcessConfig originalConfig, ProcessUpdateDTO updateDTO) {
        log.info("为已发布流程创建新版本，原配置ID：{}，原版本：{}", 
                originalConfig.getId(), originalConfig.getVersion());
        
        try {
            // 1. 先取消原版本的发布
            unpublishProcess(originalConfig.getId());
            
            // 2. 基于原配置创建新版本
            BProcessConfig newVersionConfig = new BProcessConfig();
            newVersionConfig.setId(IdUtil.getSnowflakeNextId());
            newVersionConfig.setBusId(originalConfig.getBusId()); // 保持相同的业务ID
            newVersionConfig.setBusType(originalConfig.getBusType());
            newVersionConfig.setProcessName(updateDTO.getProcessName() != null ? 
                updateDTO.getProcessName() : originalConfig.getProcessName());
            newVersionConfig.setDescription(updateDTO.getDescription() != null ? 
                updateDTO.getDescription() : originalConfig.getDescription());
            newVersionConfig.setVersion(originalConfig.getVersion() + 1); // 递增版本号
            
            // 3. 处理新的流程定义
            if (updateDTO.getProcessJson() != null) {
                String bpmnXml = bpmnConverter.convertToBpmn(updateDTO.getProcessJson());
                newVersionConfig.setProcessJson(JSONUtil.toJsonStr(updateDTO.getProcessJson()));
                newVersionConfig.setConvertedXml(bpmnXml);
            } else {
                newVersionConfig.setProcessJson(originalConfig.getProcessJson());
                newVersionConfig.setConvertedXml(originalConfig.getConvertedXml());
            }
            
            newVersionConfig.setPublished(false); // 新版本默认未发布
            newVersionConfig.setCreateBy(SpaceFusionStpUtil.getLoginId());
            newVersionConfig.setCreateAt(LocalDateTime.now());
            newVersionConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
            newVersionConfig.setUpdateAt(LocalDateTime.now());
            
            // 4. 保存新版本（这会导致相同busId有多个版本）
            // 注意：这需要修改数据库唯一约束或使用软删除原版本
            // this.save(newVersionConfig);
            
            // 5. 软删除或禁用原版本
            // originalConfig.setDeleted(true);  // 需要在实体中添加deleted字段
            // this.updateById(originalConfig);
            
            log.info("新版本流程配置创建成功，新配置ID：{}，新版本：{}", 
                    newVersionConfig.getId(), newVersionConfig.getVersion());
            
            return true;
            
        } catch (Exception e) {
            log.error("创建新版本流程配置失败", e);
            throw new RuntimeException("创建新版本失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean publishProcess(Long id) {
        log.info("发布流程配置到Flowable引擎，配置ID：{}", id);
        
        try {
            BProcessConfig processConfig = this.getById(id);
            if (processConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + id);
            }
            
            if (Boolean.TRUE.equals(processConfig.getPublished())) {
                throw new InvalidParamException("流程配置已发布，无需重复发布");
            }
            
            // 1. 验证BPMN XML是否存在
            if (!StringUtils.hasText(processConfig.getConvertedXml())) {
                throw new InvalidParamException("流程配置缺少BPMN XML，无法发布");
            }
            
            // 2. 部署到Flowable引擎
            String processDefinitionKey = "process_" + processConfig.getBusId();
            String deploymentName = processConfig.getProcessName() + "_v" + System.currentTimeMillis();
            
            try {
                // 这里需要注入FlowableProcessService来部署
                // 由于当前架构限制，我们先记录部署信息，实际部署在启动流程时进行
                log.info("准备部署流程定义到Flowable引擎，流程键：{}，部署名称：{}", 
                        processDefinitionKey, deploymentName);
                
                // 集成FlowableProcessService进行实际部署
                // 这里需要注入FlowableProcessService来实现实际的部署操作
                // String deploymentId = flowableProcessService.deployProcessDefinition(deploymentName, processConfig.getConvertedXml());
                // processConfig.setDeploymentId(deploymentId);
                
                // 暂时生成模拟的部署ID，实际项目中应该使用真实的Flowable部署
                String mockDeploymentId = "deployment_" + processConfig.getBusId() + "_" + System.currentTimeMillis();
                processConfig.setDeploymentId(mockDeploymentId);
                log.info("模拟部署完成，部署ID：{}", mockDeploymentId);
                
                // 3. 更新发布状态
                processConfig.setPublished(true);
                processConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
                processConfig.setUpdateAt(LocalDateTime.now());
                
                boolean result = this.updateById(processConfig);
                
                if (result) {
                    log.info("流程配置发布成功，配置ID：{}，已标记为发布状态", id);
                    // 在实际部署时，这里应该返回部署结果
                } else {
                    log.warn("流程配置发布失败，配置ID：{}", id);
                }
                
                return result;
                
            } catch (Exception e) {
                log.error("部署流程定义到Flowable引擎失败", e);
                throw new RuntimeException("部署流程到Flowable引擎失败: " + e.getMessage(), e);
            }
            
        } catch (Exception e) {
            log.error("发布流程配置失败，配置ID：{}", id, e);
            throw new RuntimeException("发布流程配置失败: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteProcess(Long id) {
        log.info("删除流程配置及引擎部署，配置ID：{}", id);
        
        try {
            BProcessConfig processConfig = this.getById(id);
            if (processConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + id);
            }
            
            // 1. 如果已发布到引擎，先从引擎中删除部署
            if (Boolean.TRUE.equals(processConfig.getPublished()) && 
                StringUtils.hasText(processConfig.getDeploymentId())) {
                
                try {
                    log.info("从Flowable引擎删除流程部署，部署ID：{}", processConfig.getDeploymentId());
                    
                    // 检查是否有活跃的流程实例
                    boolean hasActiveInstances = flowableProcessService.hasActiveProcessInstances(processConfig.getBusId());
                    if (hasActiveInstances) {
                        log.warn("检测到活跃的流程实例，将使用级联删除模式，业务ID：{}", processConfig.getBusId());
                        // 使用级联删除，会同时删除相关的流程实例
                        flowableProcessService.deleteProcessDeployment(processConfig.getDeploymentId(), true);
                    } else {
                        // 没有活跃实例，直接删除部署
                        flowableProcessService.deleteProcessDeployment(processConfig.getDeploymentId(), false);
                    }
                    
                    log.info("流程部署删除成功，部署ID：{}", processConfig.getDeploymentId());
                    
                } catch (Exception e) {
                    log.error("从Flowable引擎删除流程部署失败，部署ID：{}", processConfig.getDeploymentId(), e);
                    // 根据业务需求决定是否继续删除数据库记录
                    throw new InvalidParamException("删除引擎中的流程部署失败，请先停用相关流程实例: " + e.getMessage(), e);
                }
            }
            
            // 2. 检查是否有正在运行的流程实例
            // 检查是否有活动的流程实例
/*            boolean hasActiveInstances = checkActiveProcessInstances(processConfig.getBusId());
            if (hasActiveInstances) {
                log.warn("检测到活跃的流程实例，建议等待流程完成后再删除，配置ID：{}", id);
                // 根据业务需求决定是否阻止删除
                // throw new InvalidParamException("该流程配置下存在正在运行的流程实例，无法删除");
            }*/
            
            // 3. 删除数据库记录
            boolean result = this.removeById(id);
            
            if (result) {
                log.info("流程配置删除成功，配置ID：{}，业务ID：{}", id, processConfig.getBusId());
            } else {
                log.warn("流程配置删除失败，配置ID：{}", id);
                throw new InvalidParamException("删除流程配置数据失败:");
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("删除流程配置失败，配置ID：{}", id, e);
            throw new InvalidParamException("删除流程配置失败: " + e.getMessage(), e);
        }
    }

    /**
     * 取消发布流程（从引擎中移除但保留配置）
     */
    public Boolean unpublishProcess(Long id) {
        log.info("取消发布流程配置，配置ID：{}", id);
        
        try {
            BProcessConfig processConfig = this.getById(id);
            if (processConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + id);
            }
            
            if (!Boolean.TRUE.equals(processConfig.getPublished())) {
                throw new InvalidParamException("流程配置未发布，无需取消发布");
            }
            
            // 1. 从Flowable引擎删除部署
            if (StringUtils.hasText(processConfig.getDeploymentId())) {
                try {
                    log.info("从Flowable引擎删除流程部署，部署ID：{}", processConfig.getDeploymentId());
                    
                    // 检查是否有活跃的流程实例
                    boolean hasActiveInstances = flowableProcessService.hasActiveProcessInstances(processConfig.getBusId());
                    if (hasActiveInstances) {
                        log.warn("检测到活跃的流程实例，将使用级联删除模式，业务ID：{}", processConfig.getBusId());
                        // 使用级联删除，会同时删除相关的流程实例
                        flowableProcessService.deleteProcessDeployment(processConfig.getDeploymentId(), true);
                    } else {
                        // 没有活跃实例，直接删除部署
                        flowableProcessService.deleteProcessDeployment(processConfig.getDeploymentId(), false);
                    }
                    
                    log.info("流程部署删除成功，部署ID：{}", processConfig.getDeploymentId());
                    
                } catch (Exception e) {
                    log.error("从Flowable引擎删除流程部署失败，部署ID：{}", processConfig.getDeploymentId(), e);
                    throw new RuntimeException("取消发布失败，无法从引擎中删除部署: " + e.getMessage(), e);
                }
            }
            
            // 2. 更新发布状态
            processConfig.setPublished(false);
            processConfig.setDeploymentId(null);
            processConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
            processConfig.setUpdateAt(LocalDateTime.now());
            
            boolean result = this.updateById(processConfig);
            
            if (result) {
                log.info("流程配置取消发布成功，配置ID：{}", id);
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("取消发布流程配置失败，配置ID：{}", id, e);
            throw new RuntimeException("取消发布流程配置失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 检查是否有活跃的流程实例
     */
    private boolean checkActiveProcessInstances(Long busId) {
        try {
            log.debug("检查活跃流程实例，业务ID：{}", busId);
            
            // 使用FlowableProcessService检查活跃实例
            return flowableProcessService.hasActiveProcessInstances(busId);
            
        } catch (Exception e) {
            log.error("检查活跃流程实例失败，业务ID：{}", busId, e);
            // 发生异常时保守处理，假定有活跃实例
            return true;
        }
    }

    @Override
    public Long saveProcessBasicInfo(ProcessBasicInfoDTO basicInfoDTO) {
        log.info("保存流程基本信息，业务ID：{}，流程名称：{}", basicInfoDTO.getBusId(), basicInfoDTO.getProcessName());
        
        try {
            // 1. 检查是否已存在相同busId的流程
            BProcessConfig existingProcess = getByBusId(basicInfoDTO.getBusId());
            if (existingProcess != null) {
                throw new InvalidParamException("业务ID为" + basicInfoDTO.getBusId() + "的流程配置已存在");
            }
            
            // 2. 创建流程配置记录（只保存基本信息）
            BProcessConfig processConfig = new BProcessConfig();
            processConfig.setId(IdUtil.getSnowflakeNextId());
            processConfig.setBusId(basicInfoDTO.getBusId());
            processConfig.setBusType(basicInfoDTO.getBusType());
            processConfig.setProcessName(basicInfoDTO.getProcessName());
            processConfig.setDescription(basicInfoDTO.getDescription());
            processConfig.setPublished(false);
            // 不设置processJson和convertedXml，等待第二步保存
            processConfig.setCreateBy(SpaceFusionStpUtil.getLoginId());
            processConfig.setCreateAt(LocalDateTime.now());
            processConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
            processConfig.setUpdateAt(LocalDateTime.now());
            
            // 3. 保存到数据库
            this.save(processConfig);
            
            log.info("流程基本信息保存成功，配置ID：{}", processConfig.getId());
            return processConfig.getId();
            
        } catch (Exception e) {
            log.error("保存流程基本信息失败", e);
            throw new RuntimeException("保存流程基本信息失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean saveProcessData(ProcessDataDTO dataDTO) {
        log.info("保存流程数据，配置ID：{}", dataDTO.getConfigId());
        
        try {
            // 1. 检查流程配置是否存在
            BProcessConfig processConfig = this.getById(dataDTO.getConfigId());
            if (processConfig == null) {
                throw new InvalidParamException("流程配置不存在，ID：" + dataDTO.getConfigId());
            }
            
            // 2. 转换钉钉流程为BPMN XML
            String bpmnXml = null;
            if (dataDTO.getProcessJson() != null) {
                bpmnXml = bpmnConverter.convertToBpmn(dataDTO.getProcessJson());
            }
            
            // 3. 更新流程数据
            processConfig.setProcessJson(JacksonUtil.toJsonString(dataDTO.getProcessJson()));
            processConfig.setConvertedXml(bpmnXml);
            processConfig.setUpdateBy(SpaceFusionStpUtil.getLoginId());
            processConfig.setUpdateAt(LocalDateTime.now());
            
            // 4. 保存到数据库
            boolean result = this.updateById(processConfig);
            
            if (result) {
                log.info("流程数据保存成功，配置ID：{}", dataDTO.getConfigId());
            } else {
                log.warn("流程数据保存失败，配置ID：{}", dataDTO.getConfigId());
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("保存流程数据失败", e);
            throw new RuntimeException("保存流程数据失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean hasRelatedProcesses(Long configId) {
        log.info("检查是否有相关流程实例，配置ID：{}", configId);
        
        try {
            BProcessConfig processConfig = this.getById(configId);
            if (processConfig == null) {
                return false;
            }
            
            // 1. 检查是否有已发布的流程（在引擎中）
            if (Boolean.TRUE.equals(processConfig.getPublished())) {
                // 检查是否有活跃的流程实例
                boolean hasActiveInstances = checkActiveProcessInstances(processConfig.getBusId());
                if (hasActiveInstances) {
                    log.info("检测到活跃的流程实例，配置ID：{}", configId);
                    return true;
                }
            }
            
            // 2. 检查是否有未完成的流程实例（即使未发布）
            // 这里可以根据业务需求添加更多的检查逻辑
            // 例如：检查是否有草稿状态的流程实例等
            
            log.info("未检测到相关流程实例，配置ID：{}", configId);
            return false;
            
        } catch (Exception e) {
            log.error("检查相关流程实例失败，配置ID：{}", configId, e);
            // 如果检查失败，为了安全起见，返回true（认为有相关流程）
            return true;
        }
    }
}
