package com.sf.form.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.BProcessVersionMapper;
import com.sf.form.model.dto.ProcessVersionCreateDTO;
import com.sf.form.model.dto.ProcessVersionQueryDTO;
import com.sf.form.model.dto.ProcessVersionUpdateDTO;
import com.sf.form.model.entity.BProcessVersion;
import com.sf.form.model.vo.ProcessVersionVO;
import com.sf.form.service.IBProcessDefinitionService;
import com.sf.form.service.IBProcessVersionService;
import com.sf.form.service.IFlowableProcessService;
import com.sf.form.utils.DingTalkToBpmnConverter;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 流程版本表，存储流程的各个版本信息 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProcessVersionServiceImpl extends ServiceImpl<BProcessVersionMapper, BProcessVersion> implements IBProcessVersionService {

    private final IBProcessDefinitionService processDefinitionService;
    private final DingTalkToBpmnConverter bpmnConverter;
    private final ObjectMapper objectMapper;

    @Autowired
    @Lazy
    private IFlowableProcessService flowableProcessService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProcessVersion(ProcessVersionCreateDTO createDTO) {
        log.info("创建流程版本，流程定义ID：{}，是否发布：{}", createDTO.getProcessDefinitionId(), createDTO.getPublished());
        createDTO.getProcessJson().valid();
        // 检查流程定义是否存在
        var processDefinition = processDefinitionService.getById(createDTO.getProcessDefinitionId());
        if (processDefinition == null) {
            throw new InvalidParamException("流程定义不存在，ID：" + createDTO.getProcessDefinitionId());
        }
        // 如果流程版本中存在未发布的流程，则告诉前端不能保存多个设计中的流程
        boolean hadUnpublishedVersion = this.lambdaQuery().eq(BProcessVersion::getProcessDefinitionId, processDefinition.getId())
                .eq(BProcessVersion::getIsLatest, true)
                .eq(BProcessVersion::getPublished, false).count() > 0;
        if (hadUnpublishedVersion) {
            throw new InvalidParamException("当前流程有未发布的版本，请先保存并发布该流程！");
        }
        
        // 获取下一个版本号
        Integer nextVersion = baseMapper.getNextVersionNumber(createDTO.getProcessDefinitionId());
        
        // 生成版本名称
        String versionName = "流程版本V" + nextVersion;
        
        // 转换钉钉流程到BPMN XML
/*        String bpmnXml;
        try {
            bpmnXml = bpmnConverter.convertToBpmn(createDTO.getProcessJson());
        } catch (Exception e) {
            log.error("转换钉钉流程到BPMN失败", e);
            throw new InvalidParamException("流程转换失败：" + e.getMessage());
        }*/
        
        // 创建流程版本
        BProcessVersion processVersion = new BProcessVersion();
        processVersion.setProcessDefinitionId(createDTO.getProcessDefinitionId());
        processVersion.setVersion(nextVersion);
        processVersion.setVersionName(versionName);
        
        try {
            processVersion.setProcessJson(objectMapper.writeValueAsString(createDTO.getProcessJson()));
        } catch (Exception e) {
            log.error("序列化流程JSON失败", e);
            throw new InvalidParamException("序列化流程JSON失败：" + e.getMessage());
        }
        
//        processVersion.setConvertedXml(bpmnXml);
        processVersion.setPublished(createDTO.getPublished());
        processVersion.setIsLatest(true);
        processVersion.setCreateBy(SpaceFusionStpUtil.getLoginId());
        processVersion.setCreateAt(LocalDateTime.now());
        processVersion.setUpdateAt(LocalDateTime.now());
        processVersion.setUpdateBy(SpaceFusionStpUtil.getLoginId());
        
        // 如果是直接发布，则部署到Flowable
/*        if (Boolean.TRUE.equals(createDTO.getPublished())) {
            try {
                String deploymentId = deployToFlowable(processVersion, bpmnXml);
                processVersion.setDeploymentId(deploymentId);
                log.info("流程版本部署到Flowable成功，部署ID：{}", deploymentId);
            } catch (Exception e) {
                log.error("部署流程版本到Flowable失败", e);
                throw new InvalidParamException("部署流程版本失败：" + e.getMessage());
            }
        }
        */
        // 保存版本
        // 1.捕捉重复异常
        // 2.捕抓异常
        try {
            boolean result = this.save(processVersion);
            if (!result) {
                throw new InvalidParamException("创建流程版本失败");
            }
        } catch (DuplicateKeyException e){
            throw new InvalidParamException("创建流程版本失败，请确保没有人在同时操作当前业务的设计流程！", e);
        } catch (DataIntegrityViolationException e) {
            throw new InvalidParamException("创建流程版本失败，请确保没有人在同时操作当前业务的设计流程！", e);
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidParamException("保存会议异常，请联系管理员！", e);
        }
        
        // 更新其他版本为非最新版本
        baseMapper.updateOtherVersionsToNotLatest(createDTO.getProcessDefinitionId(), processVersion.getId());

        log.info("流程版本创建成功，版本ID：{}，版本号：{}", processVersion.getId(), nextVersion);
        return processVersion.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateProcessVersion(ProcessVersionUpdateDTO updateDTO) {
        log.info("更新流程版本，版本ID：{}", updateDTO.getVersionId());

        updateDTO.getProcessJson().valid();
        
        // 检查版本是否存在且为草稿状态
        BProcessVersion existingVersion = this.getById(updateDTO.getVersionId());
        if (existingVersion == null) {
            throw new InvalidParamException("流程版本不存在，ID：" + updateDTO.getVersionId());
        }
        
        if (Boolean.TRUE.equals(existingVersion.getPublished())) {
            throw new InvalidParamException("已发布的版本不允许修改");
        }
        
       /* // 转换钉钉流程到BPMN XML
        String bpmnXml;
        try {
            bpmnXml = bpmnConverter.convertToBpmn(updateDTO.getProcessJson());
        } catch (Exception e) {
            log.error("转换钉钉流程到BPMN失败", e);
            throw new InvalidParamException("流程转换失败：" + e.getMessage());
        }*/
        
        // 更新版本信息
        LambdaUpdateWrapper<BProcessVersion> updateWrapper = new LambdaUpdateWrapper<>();
        try {
            updateWrapper.eq(BProcessVersion::getId, updateDTO.getVersionId())
                        .set(BProcessVersion::getProcessJson, objectMapper.writeValueAsString(updateDTO.getProcessJson()))
//                        .set(BProcessVersion::getConvertedXml, bpmnXml)
                        .set(BProcessVersion::getUpdateAt, LocalDateTime.now())
                        .set(BProcessVersion::getUpdateBy, SpaceFusionStpUtil.getLoginId());
        } catch (Exception e) {
            log.error("序列化流程JSON失败", e);
            throw new InvalidParamException("序列化流程JSON失败：" + e.getMessage());
        }
        
        boolean result = this.update(updateWrapper);
        if (!result) {
            throw new InvalidParamException("更新流程版本失败");
        }
        
        log.info("流程版本更新成功，版本ID：{}", updateDTO.getVersionId());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean publishProcessVersion(Long versionId) {
        log.info("发布流程版本，版本ID：{}", versionId);
        
        // 检查版本是否存在
        BProcessVersion processVersion = this.getById(versionId);
        if (processVersion == null) {
            throw new InvalidParamException("流程版本不存在，ID：" + versionId);
        }
        
        if (Boolean.TRUE.equals(processVersion.getPublished())) {
            throw new InvalidParamException("该版本已经发布");
        }
        
        // 部署到Flowable
        try {
//            String deploymentId = deployToFlowable(processVersion, processVersion.getConvertedXml());
            
            // 更新版本状态
            LambdaUpdateWrapper<BProcessVersion> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BProcessVersion::getId, versionId)
                        .set(BProcessVersion::getPublished, true)
//                        .set(BProcessVersion::getDeploymentId, deploymentId)
                        .set(BProcessVersion::getUpdateAt, LocalDateTime.now())
                        .set(BProcessVersion::getUpdateBy, SpaceFusionStpUtil.getLoginId());
            
            boolean result = this.update(updateWrapper);
            if (!result) {
                throw new InvalidParamException("更新流程版本状态失败");
            }
            
//            log.info("流程版本发布成功，版本ID：{}，部署ID：{}", versionId, deploymentId);
            return true;
            
        } catch (Exception e) {
            log.error("发布流程版本失败", e);
            throw new InvalidParamException("发布流程版本失败：" + e.getMessage());
        }
    }

    @Override
    public IPage<ProcessVersionVO> queryProcessVersions(ProcessVersionQueryDTO queryDTO) {
        Page<ProcessVersionVO> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        return baseMapper.queryProcessVersions(page, queryDTO);
    }

    @Override
    public ProcessVersionVO getProcessVersionDetail(Long versionId) {
        return baseMapper.getProcessVersionDetail(versionId);
    }

    @Override
    public List<ProcessVersionVO> getVersionsByProcessDefinitionId(Long processDefinitionId) {
        return baseMapper.getVersionsByProcessDefinitionId(processDefinitionId);
    }

    @Override
    public ProcessVersionVO getLatestVersion(Long processDefinitionId) {
        return baseMapper.getLatestVersion(processDefinitionId);
    }

    @Override
    public ProcessVersionVO getLatestPublishedVersion(Long processDefinitionId) {
        return baseMapper.getLatestPublishedVersion(processDefinitionId);
    }

    @Override
    public ProcessVersionVO getLatestPublishedVersionByBusiness(Long busId, Integer busType) {
        return baseMapper.getLatestPublishedVersionByBusiness(busId, busType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteProcessVersion(Long versionId) {
        log.info("删除流程版本，版本ID：{}", versionId);
        
        // 检查版本是否存在
        BProcessVersion processVersion = this.getById(versionId);
        if (processVersion == null) {
            throw new InvalidParamException("流程版本不存在，ID：" + versionId);
        }
        
        if (Boolean.TRUE.equals(processVersion.getPublished())) {
            throw new InvalidParamException("已发布的版本不允许删除");
        }
        
        boolean result = this.removeById(versionId);
        if (!result) {
            throw new InvalidParamException("删除流程版本失败");
        }
        
        log.info("流程版本删除成功，版本ID：{}", versionId);
        return true;
    }

    @Override
    public ProcessVersionVO getProcessVersionByDeploymentId(String deploymentId) {
        log.info("根据部署ID获取流程版本，部署ID：{}", deploymentId);
        
        if (deploymentId == null || deploymentId.trim().isEmpty()) {
            log.warn("部署ID为空，无法查询流程版本");
            return null;
        }
        
        return baseMapper.getProcessVersionByDeploymentId(deploymentId);
    }

    /**
     * 部署流程版本到Flowable
     */
    private String deployToFlowable(BProcessVersion processVersion, String bpmnXml) {
        try {
            // 获取流程定义信息
            var processDefinition = processDefinitionService.getById(processVersion.getProcessDefinitionId());
            if (processDefinition == null) {
                throw new InvalidParamException("流程定义不存在，ID：" + processVersion.getProcessDefinitionId());
            }
            
            // 生成流程定义键和部署名称
            String processDefinitionKey = "process_" + processDefinition.getBusId() + "_" + processDefinition.getBusType();
            String deploymentName = "流程定义_" + processDefinition.getBusId() + "_版本_" + processVersion.getVersion();
            
            // 调用Flowable服务进行部署
            String deploymentId = flowableProcessService.deployProcessDefinition(
                deploymentName, 
                processDefinitionKey, 
                bpmnXml
            );
            
            log.info("流程版本部署到Flowable成功，版本ID：{}，部署ID：{}，流程定义键：{}", 
                processVersion.getId(), deploymentId, processDefinitionKey);
            return deploymentId;
        } catch (Exception e) {
            log.error("部署流程版本到Flowable失败", e);
            throw new InvalidParamException("部署流程版本失败：" + e.getMessage());
        }
    }
}
