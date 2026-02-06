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
 * 钉钉考勤原始记录表
 * </p>
 *
 * @author Wh
 * @since 2026-02-05
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_ding_attendance_record")
public class BDingAttendanceRecord implements Serializable {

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
     * 钉钉用户ID
     */
    private String dingId;

    /**
     * 考勤日期
     */
    private LocalDate workDate;

    /**
     * 打卡类型：OnDuty上班/OffDuty下班
     */
    private String checkType;

    /**
     * 数据来源：USER正常/APPROVE补卡/SYSTEM系统
     */
    private String sourceType;

    /**
     * 打卡结果：Normal正常/Early早退/Late迟到/SeriousLate严重迟到
     */
    private String timeResult;

    /**
     * 地点结果：Normal正常/Outside范围外/NotSigned未打卡
     */
    private String locationResult;

    /**
     * 实际打卡时间
     */
    private LocalDateTime userCheckTime;

    /**
     * 基准打卡时间
     */
    private LocalDateTime baseCheckTime;

    /**
     * 打卡设备
     */
    private String checkDevice;

    /**
     * 打卡方式
     */
    private String checkMethod;

    /**
     * 打卡地址
     */
    private String userAddress;

    /**
     * 打卡纬度
     */
    private BigDecimal userLatitude;

    /**
     * 打卡经度
     */
    private BigDecimal userLongitude;

    /**
     * 关联的审批ID
     */
    private String approveId;

    /**
     * 是否有效
     */
    private Boolean isValid;

    /**
     * 无效原因
     */
    private String invalidReason;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 补卡申请时间
     */
    private LocalDateTime makeupApplyTime;

    /**
     * 补卡审批通过时间
     */
    private LocalDateTime makeupApproveTime;

    /**
     * 是否跨月补卡
     */
    private Boolean isCrossMonthMakeup;
}
