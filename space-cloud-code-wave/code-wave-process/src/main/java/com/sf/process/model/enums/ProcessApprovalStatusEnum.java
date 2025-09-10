package com.sf.process.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 流程审批状态枚举
 * 基于Flowable7的流程状态定义
 *
 * @author system
 * @since 2025-01-01
 */
@Getter
@AllArgsConstructor
public enum ProcessApprovalStatusEnum {

    /**
     * 0 - 草稿状态
     * 流程尚未启动，仅保存了数据
     */
    DRAFT(0, "草稿"),

    /**
     * 1 - 已启动
     * 流程实例已创建并启动，等待第一个审批节点处理
     */
    STARTED(1, "已启动"),

    /**
     * 2 - 审批中
     * 流程正在进行中，有活动的任务节点待处理
     */
    IN_PROGRESS(2, "审批中"),

    /**
     * 3 - 已暂停
     * 流程已被暂停，所有活动任务都处于暂停状态
     */
    SUSPENDED(3, "已暂停"),

    /**
     * 4 - 已完成
     * 流程已正常结束，所有任务都已完成
     */
    COMPLETED(4, "已完成"),

    /**
     * 5 - 已拒绝
     * 流程在某个审批节点被拒绝，流程终止
     */
    REJECTED(5, "已拒绝"),

    /**
     * 6 - 已撤销
     * 流程被申请人或管理员撤销
     */
    CANCELLED(6, "已撤销"),

    /**
     * 7 - 异常终止
     * 流程因异常情况终止（如系统错误、超时等）
     */
    TERMINATED(7, "异常终止"),

    /**
     * 8 - 已回退
     * 流程被回退到之前的节点重新处理
     */
    ROLLBACK(8, "已回退"),

    /**
     * 9 - 等待条件
     * 流程在条件网关等待条件满足
     */
    WAITING_CONDITION(9, "等待条件"),

    /**
     * 10 - 等待信号
     * 流程在信号事件等待外部信号
     */
    WAITING_SIGNAL(10, "等待信号"),

    /**
     * 11 - 等待消息
     * 流程在消息事件等待外部消息
     */
    WAITING_MESSAGE(11, "等待消息"),

    /**
     * 12 - 等待定时
     * 流程在定时器事件等待时间到达
     */
    WAITING_TIMER(12, "等待定时");

    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;      // 描述

    @JsonCreator
    public static ProcessApprovalStatusEnum getEnum(Integer status) {
        if (status == null) {
            return null;
        }
        ProcessApprovalStatusEnum[] enums = ProcessApprovalStatusEnum.values();
        for (ProcessApprovalStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    /**
     * 判断是否为进行中的状态
     */
    public boolean isInProgress() {
        return this == IN_PROGRESS || 
               this == WAITING_CONDITION || 
               this == WAITING_SIGNAL || 
               this == WAITING_MESSAGE || 
               this == WAITING_TIMER;
    }

    /**
     * 判断是否为最终状态（不可再变更）
     */
    public boolean isFinalStatus() {
        return this == COMPLETED || 
               this == REJECTED || 
               this == CANCELLED || 
               this == TERMINATED;
    }

    /**
     * 判断是否可以撤销
     */
    public boolean canCancel() {
        return this == DRAFT || 
               this == STARTED || 
               this == IN_PROGRESS || 
               this == SUSPENDED ||
               this == ROLLBACK;
    }

    /**
     * 判断是否可以暂停
     */
    public boolean canSuspend() {
        return this == STARTED || 
               this == IN_PROGRESS || 
               this == ROLLBACK;
    }

    /**
     * 判断是否可以恢复
     */
    public boolean canResume() {
        return this == SUSPENDED;
    }
} 