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
 * 
 * </p>
 *
 * @author Wh
 * @since 2026-02-05
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_ding_leave_origin_record")
public class BDingLeaveOriginRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 持续时长
     */
    private BigDecimal duration;

    /**
     * 持续时长单位
     */
    private String durationType;

    /**
     * 请假类型
     */
    private String leaveType;

    /**
     * 请假类型中文
     */
    private String leaveTypeCh;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 请假事由
     */
    private String leaveReason;

    private String valueJson;

    private String responseJson;

    /**
     * 时长（小时）
     */
    private BigDecimal durationHours;

    /**
     * 时长（天）
     */
    private BigDecimal durationDays;

    private LocalDateTime extStartTime;

    private LocalDateTime extEndTime;

    private String startTimeStr;

    private String endTimeStr;
}
