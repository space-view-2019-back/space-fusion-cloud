package com.sf.process.util;

import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.process.model.enums.ProcessApprovalStatusEnum;
import lombok.extern.slf4j.Slf4j;

/**
 * 流程状态映射工具类
 * 将 ProcessApprovalStatusEnum (Flowable状态) 映射到 ProcessStatusEnum (业务状态)
 * 
 * @author system
 * @since 2025-01-01
 */
@Slf4j
public class ProcessStatusMappingUtil {

    /**
     * 将 ProcessApprovalStatusEnum 映射到 SfProcessStatusEnum
     * 
     * @param approvalStatus Flowable审批状态
     * @return 业务状态枚举
     */
    public static SfProcessStatusEnum mapToProcessStatus(ProcessApprovalStatusEnum approvalStatus) {
        if (approvalStatus == null) {
            log.warn("ProcessApprovalStatusEnum 为 null，返回默认状态 UN_START");
            return SfProcessStatusEnum.UN_START;
        }

        switch (approvalStatus) {
            case DRAFT:
                // 草稿状态 -> 未开始
                return SfProcessStatusEnum.UN_START;
                
            case STARTED:
            case IN_PROGRESS:
            case WAITING_CONDITION:
            case WAITING_SIGNAL:
            case WAITING_MESSAGE:
            case WAITING_TIMER:
                // 各种进行中状态 -> 流程中
                return SfProcessStatusEnum.IN_PROGRESS;
                
            case COMPLETED:
                // 已完成 -> 已通过
                return SfProcessStatusEnum.COMPLETED;
                
            case REJECTED:
                // 已拒绝 -> 已拒绝
                return SfProcessStatusEnum.REJECTED;
                
            case CANCELLED:
            case TERMINATED:
                // 已撤销、异常终止 -> 已撤销
                return SfProcessStatusEnum.REVOKED;
                
            case SUSPENDED:
            case ROLLBACK:
                // 已暂停、已回退 -> 流程中（暂停状态仍算流程中）
                return SfProcessStatusEnum.IN_PROGRESS;
                
            default:
                log.warn("未知的 ProcessApprovalStatusEnum: {}，返回默认状态 UN_START", approvalStatus);
                return SfProcessStatusEnum.UN_START;
        }
    }

    /**
     * 根据 Flowable 事件类型映射到 SfProcessStatusEnum
     * 
     * @param eventType Flowable 事件类型
     * @return 业务状态枚举
     */
    public static SfProcessStatusEnum mapFromEventType(String eventType) {
        if (eventType == null) {
            return SfProcessStatusEnum.UN_START;
        }

        switch (eventType) {
            case "PROCESS_INSTANCE_STARTED":
                return SfProcessStatusEnum.IN_PROGRESS;
                
            case "PROCESS_INSTANCE_COMPLETED":
                return SfProcessStatusEnum.COMPLETED;
                
            case "PROCESS_INSTANCE_CANCELLED":
                return SfProcessStatusEnum.REVOKED;
                
            case "TASK_CREATED":
            case "TASK_ASSIGNED":
            case "TASK_OWNER_CHANGED":
            case "TASK_DELEGATION_CHANGED":
            case "ACTIVITY_STARTED":
                return SfProcessStatusEnum.IN_PROGRESS;
                
            case "TASK_COMPLETED":
            case "ACTIVITY_COMPLETED":
                return SfProcessStatusEnum.IN_PROGRESS;
                
            case "TASK_DELETED":
            case "ACTIVITY_CANCELLED":
                return SfProcessStatusEnum.REVOKED;
                
            default:
                log.debug("未映射的 Flowable 事件类型: {}，返回默认状态 UN_START", eventType);
                return SfProcessStatusEnum.UN_START;
        }
    }

    /**
     * 获取状态描述
     * 
     * @param approvalStatus Flowable审批状态
     * @return 状态描述
     */
    public static String getStatusDescription(ProcessApprovalStatusEnum approvalStatus) {
        SfProcessStatusEnum processStatus = mapToProcessStatus(approvalStatus);
        return processStatus.getDesc();
    }

    /**
     * 获取状态图片URL
     * 
     * @param approvalStatus Flowable审批状态
     * @return 状态图片URL
     */
    public static String getStatusImageUrl(ProcessApprovalStatusEnum approvalStatus) {
        SfProcessStatusEnum processStatus = mapToProcessStatus(approvalStatus);
        return processStatus.imageName();
    }

    /**
     * 判断是否为进行中状态
     * 
     * @param approvalStatus Flowable审批状态
     * @return 是否为进行中
     */
    public static boolean isInProgress(ProcessApprovalStatusEnum approvalStatus) {
        SfProcessStatusEnum processStatus = mapToProcessStatus(approvalStatus);
        return SfProcessStatusEnum.IN_PROGRESS.equals(processStatus);
    }

    /**
     * 判断是否为最终状态
     * 
     * @param approvalStatus Flowable审批状态
     * @return 是否为最终状态
     */
    public static boolean isFinalStatus(ProcessApprovalStatusEnum approvalStatus) {
        SfProcessStatusEnum processStatus = mapToProcessStatus(approvalStatus);
        return SfProcessStatusEnum.COMPLETED.equals(processStatus) || 
               SfProcessStatusEnum.REJECTED.equals(processStatus) || 
               SfProcessStatusEnum.REVOKED.equals(processStatus);
    }
}
