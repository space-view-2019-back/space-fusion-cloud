package com.sf.schedule.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.schedule.dao.mapper.BWaveProcessMapper;
import com.sf.schedule.model.dto.BWaveProcessSubmitDTO;
import com.sf.schedule.model.dto.QueryWaveProcessCenterDTO;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.schedule.model.entity.BWaveProcess;
import com.sf.schedule.model.entity.BWaveProcessNode;
import com.sf.schedule.model.vo.ProcessConfigInfo;
import com.sf.schedule.model.vo.WaveProcessVO;
import com.sf.schedule.service.IBWaveProcessNodeService;
import com.sf.schedule.service.IBWaveProcessService;
import com.sf.schedule.service.IBProcessDefinitionService;
import com.sf.schedule.utils.DingTalkProcessConverter;
import com.sf.schedule.validator.DingTalkProcessNodeValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 流程表 服务实现类
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BWaveProcessServiceImpl extends ServiceImpl<BWaveProcessMapper, BWaveProcess> implements IBWaveProcessService {

    private final DingTalkProcessConverter processConverter;
    private final IBWaveProcessNodeService processNodeService;

    @Autowired
    private IBProcessDefinitionService processDefinitionService;

    @Autowired
    private DingTalkProcessNodeValidator processNodeValidator;

    @Autowired
    private BWaveProcessMapper waveProcessMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitProcess(BWaveProcessSubmitDTO submitDTO) {
        log.info("开始提交流程，标题：{}", submitDTO.getTitle());
        // 验证必要信息
        EntityValidateUtil.valid(submitDTO);

        // 1. 获取流程配置信息
        // 如果是外面传入则使用外面的
        ProcessConfigInfo processConfig = submitDTO.getProcessConfig();
        if(Objects.isNull(processConfig)){
            processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
                    submitDTO.getBusId(), submitDTO.getBusType().getType());
        }

        if (processConfig == null) {
            throw new RuntimeException("未找到对应的流程配置，业务ID：" + submitDTO.getRefId() + "，业务类型：" + submitDTO.getBusType());
        }

        submitDTO.setProcessVersionId(processConfig.getLatestPublishedVersion().getId());

        // 校验节点列表配置
        processNodeValidator.validateProcessNodeConfigList(submitDTO.getProcessNodeConfigList(), processConfig);

        try {
            // 1. 转换流程数据
            BWaveProcess process = processConverter.convertToProcess(submitDTO);

            // 2. 保存流程
            boolean save = this.save(process);
            if (!save) {
                throw new InvalidParamException("流程保存失败");
            }
            log.info("流程保存成功，流程ID：{}", process.getId());

            // 3. 转换并保存流程节点
            if (submitDTO.getProcessNodeConfigList() != null && !submitDTO.getProcessNodeConfigList().isEmpty()) {
                List<BWaveProcessNode> processNodes =
                    processConverter.convertToProcessNodes(process.getId(), submitDTO.getProcessNodeConfigList());
                Optional<BWaveProcessNode> bWaveProcessNodeFirstOption = processNodes.stream().filter(processNode -> processNode.getSequence().equals(1)).findFirst();
                if(!bWaveProcessNodeFirstOption.isPresent()){
                    throw new InvalidParamException("流程节点配置列表中未找到第一个节点");
                }
                BWaveProcessNode bWaveProcessNodeFirst = bWaveProcessNodeFirstOption.get();
                bWaveProcessNodeFirst.setApprovalStatus(SfProcessStatusEnum.IN_PROGRESS);
                boolean saveBatch = processNodeService.saveBatch(processNodes);
                if (!saveBatch) {
                    throw new InvalidParamException("流程节点保存失败");
                }
                log.info("流程节点保存成功，节点数量：{}", processNodes.size());
                // 发起审批
                CommonResponse<String> applyNodeResponse = processNodeService.applyNode(ApplyProcessNodeDTO.complete(bWaveProcessNodeFirst.getId(), submitDTO.getOperatorId()));
                if (!applyNodeResponse.isStatus()) {
                    throw new InvalidParamException("流程审批失败: " + applyNodeResponse.getMsg());
                }
            }

            log.info("流程提交流程完成，流程ID：{}", process.getId());
            return process.getId();

        } catch (Exception e) {
            log.error("提交流程失败", e);
            throw new InvalidParamException("提交流程失败: " + e.getMessage());
        }
    }

    @Override
    public BWaveProcess getProcessById(Long processId) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }

        BWaveProcess process = this.getById(processId);
        if (process == null) {
            throw new InvalidParamException("流程不存在，流程ID：" + processId);
        }

        return process;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProcessStatus(Long processId, SfProcessStatusEnum status, Integer handleSequence) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }
        if (status == null) {
            throw new InvalidParamException("状态不能为空");
        }

        BWaveProcess process = this.getById(processId);
        if (process == null) {
            throw new InvalidParamException("流程不存在，流程ID：" + processId);
        }

        process.setProcessStatus(status);
        process.setHandleSequence(handleSequence);
        process.setUpdateAt(LocalDateTime.now());

        this.updateById(process);
        log.info("流程状态更新成功，流程ID：{}，状态：{}，处理节点序号：{}", processId, status, handleSequence);
    }

    public Page<WaveProcessVO> centerPage(QueryWaveProcessCenterDTO queryDto) {
        return waveProcessMapper.centerPage(queryDto);
    }

    public BWaveProcess getDetail(@Param("dataId") Long dataId, @Param("refId") Long refId){
        // dataId和refId必须传其中一个
        if (dataId == null && refId == null) {
            throw new InvalidParamException("dataId和refId必须传其中一个");
        }
        return waveProcessMapper.getDetail(dataId, refId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> cancelProcess(Long processId) {
        BWaveProcess process = this.getProcessById(processId);
        if (process == null) {
            throw new InvalidParamException("流程不存在，流程ID：" + processId);
        }
        if(SfProcessStatusEnum.REVOKED.equals(process.getProcessStatus()) || SfProcessStatusEnum.REJECTED.equals(process.getProcessStatus())){
            throw new InvalidParamException("流程已撤销或拒绝，流程ID：" + processId);
        }
        process.setProcessStatus(SfProcessStatusEnum.REVOKED);
        boolean updateCancel = this.lambdaUpdate()
                .eq(BWaveProcess::getId, processId)
                .notIn(BWaveProcess::getProcessStatus, Arrays.asList(SfProcessStatusEnum.REVOKED, SfProcessStatusEnum.REJECTED))
                .set(BWaveProcess::getProcessStatus, SfProcessStatusEnum.REVOKED)
                .set(BWaveProcess::getHandleSequence, 0)
                .update();
        if(!updateCancel){
            throw new InvalidParamException("流程撤销失败");
        }
        processNodeService.sendCardMessageJustUpdate(process,process.getCreateBy());
        return CommonResponse.success();
    }


    @Override
    public Integer handApplyCount(Long loginId) {
        return waveProcessMapper.handApplyCount(loginId);
    }
}
