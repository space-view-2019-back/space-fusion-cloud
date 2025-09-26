package com.sf.form.service;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.mq.service.IRocketMQService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程卡片消息服务
 * 统一处理流程相关的钉钉卡片通知
 * 
 * @author system
 * @since 2025-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessCardMessageService {

    private final IRocketMQService rocketMQService;

    /**
     * 发送流程状态更新卡片
     * 用于更新已发送的卡片状态
     * 
     * @param processInstanceId 流程实例ID
     * @param status 流程状态
     */
    public void sendProcessStatusUpdateCard(String processInstanceId, ProcessApprovalStatusEnum status) {
        try {
            // 构建卡片参数 - 使用中文key
            Map<String, String> cardInfoMap = new HashMap<>();
            cardInfoMap.put("状态", status.getDesc());
            cardInfoMap.put("状态图片", status.imageName());
            
            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeUpdate(cardInfoMap, Long.valueOf(processInstanceId));
            
            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("流程状态更新卡片发送成功，流程实例ID：{}，状态：{}", processInstanceId, status);
            
        } catch (Exception e) {
            log.error("发送流程状态更新卡片失败，流程实例ID：{}", processInstanceId, e);
        }
    }

    /**
     * 发送流程通知卡片
     * 用于发送新的流程通知
     * 
     * @param approvalRecord 审批记录
     * @param processConfig 流程配置信息
     * @param receiverUserIds 接收用户ID列表
     * @param eventType 事件类型
     * @param message 消息内容
     */
    public void sendProcessNotificationCard(BProcessApprovalRecord approvalRecord,
                                            ProcessConfigInfo processConfig,
                                            List<Long> receiverUserIds,
                                            String eventType,
                                            String message) {
        try {
            if (receiverUserIds == null || receiverUserIds.isEmpty()) {
                log.warn("接收用户列表为空，跳过发送卡片通知");
                return;
            }

            // 构建卡片参数 - 使用中文key
            Map<String, String> cardInfoMap = buildProcessCardInfoMap(approvalRecord, processConfig, eventType, message);

            // 发送流程通知卡片
            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeProcess(
                SystemCodeEnum.CODE_WAVE_PROCESS,
                cardInfoMap,
                receiverUserIds,
                approvalRecord.getId()
            );

            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("流程通知卡片发送成功，流程实例ID：{}，事件类型：{}，接收人数：{}", 
                    approvalRecord.getProcessInstanceId(), eventType, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送流程通知卡片失败，流程实例ID：{}，事件类型：{}", 
                    approvalRecord.getProcessInstanceId(), eventType, e);
        }
    }

    /**
     * 发送流程通知卡片（使用预存的卡片数据）
     * 用于发送新的流程通知，使用预存在cardDataInfo中的基础数据
     * 
     * @param approvalRecord 审批记录
     * @param receiverUserIds 接收用户ID列表
     * @param eventType 事件类型
     * @param message 消息内容
     */
    public void sendProcessNotificationCardWithStoredData(BProcessApprovalRecord approvalRecord,
                                                         List<Long> receiverUserIds,
                                                         String eventType,
                                                         String message) {
        try {
            if (receiverUserIds == null || receiverUserIds.isEmpty()) {
                log.warn("接收用户列表为空，跳过发送卡片通知");
                return;
            }

            // 使用预存的卡片数据并更新状态信息
            Map<String, String> cardInfoMap = buildCardInfoMapFromStoredData(approvalRecord, eventType, message);

            // 发送流程通知卡片
            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeProcess(
                SystemCodeEnum.CODE_WAVE_PROCESS,
                cardInfoMap,
                receiverUserIds,
                approvalRecord.getId()
            );

            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("流程通知卡片发送成功，流程实例ID：{}，事件类型：{}，接收人数：{}", 
                    approvalRecord.getProcessInstanceId(), eventType, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送流程通知卡片失败，流程实例ID：{}，事件类型：{}", 
                    approvalRecord.getProcessInstanceId(), eventType, e);
        }
    }

    /**
     * 发送任务通知卡片
     * 用于发送任务相关的通知
     * 
     * @param approvalRecord 审批记录
     * @param processConfig 流程配置信息
     * @param receiverUserIds 接收用户ID列表
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param eventType 事件类型
     */
    public void sendTaskNotificationCard(BProcessApprovalRecord approvalRecord,
                                       ProcessConfigInfo processConfig,
                                       List<Long> receiverUserIds,
                                       String taskId,
                                       String taskName,
                                       String eventType) {
        try {
            if (receiverUserIds == null || receiverUserIds.isEmpty()) {
                log.warn("接收用户列表为空，跳过发送任务卡片通知");
                return;
            }

            // 构建卡片参数 - 使用中文key
            Map<String, String> cardInfoMap = buildTaskCardInfoMap(approvalRecord, processConfig, taskId, taskName, eventType);

            // 发送任务通知卡片
            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeProcess(
                SystemCodeEnum.CODE_WAVE_PROCESS,
                cardInfoMap,
                receiverUserIds,
                approvalRecord.getId()
            );

            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("任务通知卡片发送成功，任务ID：{}，事件类型：{}，接收人数：{}", 
                    taskId, eventType, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送任务通知卡片失败，任务ID：{}，事件类型：{}", taskId, eventType, e);
        }
    }

    /**
     * 发送任务通知卡片（使用预存的卡片数据）
     * 用于发送任务相关的通知，使用预存在cardDataInfo中的基础数据
     * 
     * @param approvalRecord 审批记录
     * @param receiverUserIds 接收用户ID列表
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param eventType 事件类型
     */
    public void sendTaskNotificationCardWithStoredData(BProcessApprovalRecord approvalRecord,
                                                      List<Long> receiverUserIds,
                                                      String taskId,
                                                      String taskName,
                                                      String eventType) {
        try {
            if (receiverUserIds == null || receiverUserIds.isEmpty()) {
                log.warn("接收用户列表为空，跳过发送任务卡片通知");
                return;
            }

            // 使用预存的卡片数据并更新任务相关信息
            Map<String, String> cardInfoMap = buildTaskCardInfoMapFromStoredData(approvalRecord, taskId, taskName, eventType);

            // 发送任务通知卡片
            DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeProcess(
                SystemCodeEnum.CODE_WAVE_PROCESS,
                cardInfoMap,
                receiverUserIds,
                approvalRecord.getId()
            );

            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
            
            log.info("任务通知卡片发送成功，任务ID：{}，事件类型：{}，接收人数：{}", 
                    taskId, eventType, receiverUserIds.size());

        } catch (Exception e) {
            log.error("发送任务通知卡片失败，任务ID：{}，事件类型：{}", taskId, eventType, e);
        }
    }

    /**
     * 构建流程卡片信息Map
     * 使用中文key，但status和status_image使用英文key
     */
    private Map<String, String> buildProcessCardInfoMap(BProcessApprovalRecord approvalRecord, 
                                                       ProcessConfigInfo processConfig, 
                                                       String eventType,
                                                       String message) {
        Map<String, String> cardInfoMap = new HashMap<>();
        cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
        cardInfoMap.put("系统", "低代码流程系统");
        String processName = getProcessName(processConfig);
        cardInfoMap.put("通知类型", processName);
        
        // 状态信息 - 使用英文key，通过SfProcessStatusEnum映射
        SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
        cardInfoMap.put("status", processStatus.getDesc());
        cardInfoMap.put("status_image", processStatus.imageName());
        
        cardInfoMap.put("事件类型", eventType);
        cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
        cardInfoMap.put("流程名称", processName);
        cardInfoMap.put("业务类型", getBusTypeDesc(processConfig.getProcessDefinition().getBusType()));
        cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
        cardInfoMap.put("消息内容", message);
        
        return cardInfoMap;
    }

    /**
     * 构建任务卡片信息Map
     * 使用中文key，但status和status_image使用英文key
     */
    private Map<String, String> buildTaskCardInfoMap(BProcessApprovalRecord approvalRecord,
                                                    ProcessConfigInfo processConfig,
                                                    String taskId,
                                                    String taskName,
                                                    String eventType) {
        Map<String, String> cardInfoMap = new HashMap<>();
        cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
        cardInfoMap.put("系统", "低代码流程系统");
        cardInfoMap.put("通知类型", "任务通知");
        
        // 状态信息 - 使用英文key，通过SfProcessStatusEnum映射
        SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
        cardInfoMap.put("status", processStatus.getDesc());
        cardInfoMap.put("status_image", processStatus.imageName());
        
        cardInfoMap.put("事件类型", eventType);
        cardInfoMap.put("任务ID", taskId);
        cardInfoMap.put("任务名称", taskName);
        cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
        String processName = getProcessName(processConfig);
        cardInfoMap.put("流程名称", processName);
        cardInfoMap.put("业务类型", getBusTypeDesc(processConfig.getProcessDefinition().getBusType()));
        cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
        
        return cardInfoMap;
    }





    /**
     * 获取流程名称
     */
    private String getProcessName(ProcessConfigInfo processConfig) {
        if (processConfig == null) {
            return "未知流程";
        }
        
        // 优先使用最新已发布版本的流程定义名称
        if (processConfig.getLatestPublishedVersion() != null 
            && processConfig.getLatestPublishedVersion().getProcessDefinitionName() != null) {
            return processConfig.getLatestPublishedVersion().getProcessDefinitionName();
        }
        
        // 如果没有已发布版本，使用默认名称
        return "流程_" + processConfig.getProcessDefinition().getBusId() + "_" + processConfig.getProcessDefinition().getBusType();
    }

    /**
     * 获取业务类型描述
     */
    private String getBusTypeDesc(Integer busType) {
        if (busType == null) {
            return "未知业务";
        }
        
        // 根据业务类型值获取描述
        ProcessBusTypeEnum busTypeEnum = ProcessBusTypeEnum.getEnum(busType);
        if (busTypeEnum == null) {
            return "未知业务";
        }
        
        switch (busTypeEnum) {
            case LOW_CODE_BUSINESS:
                return "低代码业务";
            default:
                return "未知业务";
        }
    }

    /**
     * 从预存的卡片数据构建卡片信息Map
     * 反序列化cardDataInfo，更新状态信息，然后返回完整的卡片参数
     */
    private Map<String, String> buildCardInfoMapFromStoredData(BProcessApprovalRecord approvalRecord, 
                                                              String eventType, 
                                                              String message) {
        Map<String, String> cardInfoMap = new HashMap<>();
        
        try {
            // 1. 反序列化预存的卡片数据
            if (approvalRecord.getCardDataInfo() != null && !approvalRecord.getCardDataInfo().trim().isEmpty()) {
                @SuppressWarnings("unchecked")
                Map<String, String> storedCardData = cn.hutool.json.JSONUtil.toBean(approvalRecord.getCardDataInfo(), Map.class);
                cardInfoMap.putAll(storedCardData);
            }
            
            // 2. 更新状态信息（每次都要更新）
            SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
            cardInfoMap.put("status", processStatus.getDesc());
            cardInfoMap.put("status_image", processStatus.imageName());
            
            // 3. 更新事件相关信息
            cardInfoMap.put("事件类型", eventType);
            cardInfoMap.put("消息内容", message);
            cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
            
            // 4. 确保基础信息存在
            if (!cardInfoMap.containsKey("审批记录ID")) {
                cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
            }
            if (!cardInfoMap.containsKey("系统")) {
                cardInfoMap.put("系统", "低代码流程系统");
            }
            if (!cardInfoMap.containsKey("申请时间")) {
                cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
            }
            
        } catch (Exception e) {
            log.warn("反序列化预存卡片数据失败，使用默认数据，审批记录ID：{}", approvalRecord.getId(), e);
            
            // 如果反序列化失败，使用默认数据
            cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
            cardInfoMap.put("系统", "低代码流程系统");
            cardInfoMap.put("通知类型", "流程通知");
            
            // 状态信息
            SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
            cardInfoMap.put("status", processStatus.getDesc());
            cardInfoMap.put("status_image", processStatus.imageName());
            
            cardInfoMap.put("事件类型", eventType);
            cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
            cardInfoMap.put("消息内容", message);
        }
        
        return cardInfoMap;
    }

    /**
     * 从预存的卡片数据构建任务卡片信息Map
     * 反序列化cardDataInfo，更新状态信息和任务相关信息，然后返回完整的卡片参数
     */
    private Map<String, String> buildTaskCardInfoMapFromStoredData(BProcessApprovalRecord approvalRecord, 
                                                                  String taskId, 
                                                                  String taskName, 
                                                                  String eventType) {
        Map<String, String> cardInfoMap = new HashMap<>();
        
        try {
            // 1. 反序列化预存的卡片数据
            if (approvalRecord.getCardDataInfo() != null && !approvalRecord.getCardDataInfo().trim().isEmpty()) {
                @SuppressWarnings("unchecked")
                Map<String, String> storedCardData = cn.hutool.json.JSONUtil.toBean(approvalRecord.getCardDataInfo(), Map.class);
                cardInfoMap.putAll(storedCardData);
            }
            
            // 2. 更新状态信息（每次都要更新）
            SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
            cardInfoMap.put("status", processStatus.getDesc());
            cardInfoMap.put("status_image", processStatus.imageName());
            
            // 3. 更新任务相关信息
            cardInfoMap.put("事件类型", eventType);
            cardInfoMap.put("任务ID", taskId);
            cardInfoMap.put("任务名称", taskName);
            cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("通知类型", "任务通知");
            
            // 4. 确保基础信息存在
            if (!cardInfoMap.containsKey("审批记录ID")) {
                cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
            }
            if (!cardInfoMap.containsKey("系统")) {
                cardInfoMap.put("系统", "低代码流程系统");
            }
            if (!cardInfoMap.containsKey("申请时间")) {
                cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
            }
            
        } catch (Exception e) {
            log.warn("反序列化预存卡片数据失败，使用默认数据，审批记录ID：{}", approvalRecord.getId(), e);
            
            // 如果反序列化失败，使用默认数据
            cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
            cardInfoMap.put("系统", "低代码流程系统");
            cardInfoMap.put("通知类型", "任务通知");
            
            // 状态信息
            SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
            cardInfoMap.put("status", processStatus.getDesc());
            cardInfoMap.put("status_image", processStatus.imageName());
            
            cardInfoMap.put("事件类型", eventType);
            cardInfoMap.put("任务ID", taskId);
            cardInfoMap.put("任务名称", taskName);
            cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
        }
        
        return cardInfoMap;
    }
}
