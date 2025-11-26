package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RTelemetryPlanInstructionMapper;
import com.ht.cloud.model.dto.QueryInstructionQueueDto;
import com.ht.cloud.model.entity.BInstructionApplication;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.InstructionQueueStatusEnum;
import com.ht.cloud.model.enums.InstructionStatusEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.model.vo.InstructionQueueVo;
import com.ht.cloud.model.vo.ef.AppSendResultVo;
import com.ht.cloud.sender.InstructionUploadThread;
import com.ht.cloud.service.IRTelemetryPlanInstructionService;
import com.ht.cloud.utils.SatHttpUtil;
import com.ht.cloud.utils.ServiceUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-26
 */
@Service
@Slf4j
public class RTelemetryPlanInstructionServiceImpl extends ServiceImpl<RTelemetryPlanInstructionMapper, RTelemetryPlanInstruction> implements IRTelemetryPlanInstructionService {

    @Autowired
    private RTelemetryPlanInstructionMapper telemetryPlanInstructionMapper;

    @Override
    public void updateTelemetryPlanInstruction(Integer sort, Integer size, Long telemetryPlanId) {
        telemetryPlanInstructionMapper.updateTelemetryPlanInstruction(sort, size, telemetryPlanId);
    }

    @Override
    public void updateSendFlag(Long telemetryPlanId) {
        List<RTelemetryPlanInstruction> insList =
                lambdaQuery().eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId).ne(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.TELEMETRY_PLAN.getType()).list();
        if (CollectionUtil.isEmpty(insList)) {
            log.info("{} 无指令上注，无需改变任务上注状态", telemetryPlanId);
            return;
        }
        // 可能存在多任务ID，多指令的情况，所以需要根据任务ID分组
        Map<Long, List<RTelemetryPlanInstruction>> insGroupMap =
                insList.stream().collect(Collectors.groupingBy(RTelemetryPlanInstruction::getTaskId));
        for (Long taskId : insGroupMap.keySet()) {
            List<RTelemetryPlanInstruction> groupInsList = insGroupMap.get(taskId);
            /*成功上注*/
            int sendFlag = 1;
            TaskTypeEnum taskEnum = groupInsList.get(0).getTaskType();
            if (ObjectUtil.isEmpty(taskEnum)) {
                continue;
            }
            for (RTelemetryPlanInstruction rIns : groupInsList) {
                if (!InstructionStatusEnum.HANDLE_SUCCESS.getStatus().equals(rIns.getSendStatus())) {
                    /* 只要含有不成功的，都认为失败 */
                    sendFlag = 2;
                    break;
                }
            }
            switch (taskEnum) {
                case DATA_TRANSMISSION_TASK:
                    telemetryPlanInstructionMapper.updateDataSendFlag(taskId, sendFlag);
                    break;
                case IMAGING_TASK:
                    telemetryPlanInstructionMapper.updateImageSendFlag(taskId, sendFlag);
                    break;
                default:
                    log.info("{}#{} 无需改变任务上注状态。。", taskId, taskEnum.getDesc());
                    break;
            }

        }
    }

    @Override
    public void notifyEf(Long telemetryPlanId) {
        List<RTelemetryPlanInstruction> telemetryPlanInstruction = lambdaQuery().eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId)
                .isNotNull(RTelemetryPlanInstruction::getApplicationId).list();
        log.info("8511关联指令数：{}", telemetryPlanInstruction.size());
        if (ObjectUtil.isNotNull(telemetryPlanInstruction)) {
            List<Long> applicationIdList = telemetryPlanInstruction.stream().map(RTelemetryPlanInstruction::getApplicationId).collect(Collectors.toList());
            ServiceUtil.instance.getInstructionApplicationService().lambdaQuery().in(BInstructionApplication::getId, applicationIdList).list()
                    .stream().collect(Collectors.groupingBy(BInstructionApplication::getApplicationId)).forEach((applicationId, sendInsList) -> {
                        Set<Long> sendAppIdSet = sendInsList.stream().map(BInstructionApplication::getId).collect(Collectors.toSet());
                        List<RTelemetryPlanInstruction> planInstructionList = telemetryPlanInstruction.stream().filter(item -> sendAppIdSet.contains(item.getApplicationId()))
                                .collect(Collectors.toList());
                        log.info("指令上住回调，{}@共计{}条", applicationId, sendInsList.size());
                        SatHttpUtil.execute(ServiceUtil.instance.getInsUploadNotify(), AppSendResultVo.makeResult(applicationId, planInstructionList), null);
                    });
        }

    }

    @Override
    public String pushSendList(QueryInstructionQueueDto queueDto) {
        InstructionQueueVo messageHeader = new InstructionQueueVo(InstructionQueueStatusEnum.UN_START);
        getSendList(queueDto.getTelemetryPlanId()).forEach(item -> {
            messageHeader.getMessageList().add(InstructionUploadThread.createInstructionMessageHeader(item, item.getSort()));
        });
        return messageHeader.toJson();
    }

    @Override
    public List<RTelemetryPlanInstruction> getSendList(Long telemetryPlanId) {
        return ServiceUtil.instance.getTelemetryPlanInstructionService().lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId)
//                    .notIn(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.HANDLE_SUCCESS.getStatus(), InstructionStatusEnum.REMOVE.getStatus(), InstructionStatusEnum.STOP_SEND.getStatus())
//                    .notIn(RTelemetryPlanInstruction::getInstructionSendType, InsSendTypeEnum.UN_SEND.getType(), InsSendTypeEnum.BLIND_SEND.getType())
                .orderByAsc(RTelemetryPlanInstruction::getSort).list();

    }

}
