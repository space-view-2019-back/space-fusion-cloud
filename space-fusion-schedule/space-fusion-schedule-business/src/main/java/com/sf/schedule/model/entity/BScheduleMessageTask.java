package com.sf.schedule.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.schedule.model.enums.ScheduleMessageBusTypeEnum;
import com.sf.schedule.model.enums.ScheduleMessageStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-11-28
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_schedule_message_task")
public class BScheduleMessageTask implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 业务id
     */
    private Long busId;

    /**
     * 通知类型
     */
    private ScheduleMessageBusTypeEnum busType;

    /**
     * 触发时间
     */
    private LocalDateTime triggerTime;

    /**
     * 状态
     */
    private ScheduleMessageStatusEnum status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * 重试次数
     */
    private Long retryCount;

    /**
     * 系统备注
     */
    private String systemRemark;
}
