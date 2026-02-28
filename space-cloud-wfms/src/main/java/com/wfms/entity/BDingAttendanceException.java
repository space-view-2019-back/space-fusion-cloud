package com.wfms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 钉钉考勤异常记录表
 * </p>
 *
 * @author Wh
 * @since 2026-02-05
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_ding_attendance_exception")
public class BDingAttendanceException implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 异常类型：LEAVE请假/BUSINESS_TRIP出差/FIELD_WORK外勤/REMOTE远程办公/TRAINING培训
     */
    private String exceptionType;

    /**
     * 子类型：SICK_LEAVE病假/ANNUAL_LEAVE年假/PERSONAL_LEAVE事假/HOUR_LEAVE小时假等
     */
    private String subType;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 时长（小时）
     */
    private BigDecimal durationHours;

    /**
     * 时长（天）
     */
    private BigDecimal durationDays;

    /**
     * 审批状态：PENDING待审批/APPROVED已通过/REJECTED已拒绝
     */
    private String approveStatus;

    /**
     * 钉钉审批单ID
     */
    private String approveId;

    /**
     * 审批人ID
     */
    private Long approverId;

    /**
     * 审批时间
     */
    private LocalDateTime approveTime;

    /**
     * 原因说明
     */
    private String reason;

    /**
     * 目的地（出差、外勤）
     */
    private String destination;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
