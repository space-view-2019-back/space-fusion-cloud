package com.wfms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 每日工作时长汇总表
 * </p>
 *
 * @author Wh
 * @since 2026-02-05
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("s_ding_attendance_daily_summary")
public class SDingAttendanceDailySummary implements Serializable {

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
     * 考勤日期
     */
    private LocalDate workDate;

    /**
     * 日期类型（从b_date获取）
     */
    private String dateType;

    /**
     * 是否工作日
     */
    private Boolean isWorkday;

    /**
     * 是否周末
     */
    private Boolean isWeekend;

    /**
     * 是否节假日
     */
    private Boolean isHoliday;

    /**
     * 节假日名称
     */
    private String holidayName;

    /**
     * 上班打卡时间
     */
    private LocalDateTime onWorkTime;

    /**
     * 下班打卡时间
     */
    private LocalDateTime offWorkTime;

    /**
     * 上班打卡来源类型（USER/APPROVE）
     */
    private String onWorkSourceType;

    /**
     * 下班打卡来源类型（USER/APPROVE）
     */
    private String offWorkSourceType;

    /**
     * 考勤状态：NORMAL正常/ABSENT缺勤/LEAVE请假/BUSINESS_TRIP出差/FIELD_WORK外勤/HOLIDAY休假
     */
    private String attendanceStatus;

    /**
     * 是否完整（上下班都打了卡）
     */
    private Boolean isComplete;

    /**
     * 是否有异常记录
     */
    private Boolean hasException;

    /**
     * 是否有补卡
     */
    private Boolean hasMakeup;

    /**
     * 实际打卡间隔时长（分钟）
     */
    private Integer actualWorkMinutes;

    /**
     * 扣除午休时长（分钟，默认60）
     */
    private Integer deductLunchMinutes;

    /**
     * 扣除请假时长（分钟）
     */
    private Integer deductLeaveMinutes;

    /**
     * 有效工作时长（分钟）= 实际时长 - 午休 - 请假
     */
    private Integer effectiveWorkMinutes;

    /**
     * 请假时长（小时）
     */
    private BigDecimal leaveHours;

    /**
     * 请假类型
     */
    private String leaveType;

    /**
     * 出差时长（小时）
     */
    private BigDecimal businessTripHours;

    /**
     * 外勤时长（小时）
     */
    private BigDecimal fieldWorkHours;

    /**
     * 计算说明
     */
    private String calculationNote;

    /**
     * 是否需要人工审核
     */
    private Boolean needManualReview;

    /**
     * 关联的异常记录ID
     */
    private String exceptionIds;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 是否加班（非工作日工作）
     */
    private Boolean isOvertimeWork;

    /**
     * 加班工作时长（分钟）- 实际打卡计算
     */
    private Integer overtimeWorkMinutes;

    /**
     * 是否有加班审批
     */
    private Boolean hasOvertimeApprove;

    /**
     * 审批的加班时长（分钟）
     */
    private Integer approvedOvertimeMinutes;
}
