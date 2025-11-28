package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ScheduleMessageBusTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 添加消息定时任务
 */
@Data
@Accessors(chain = true)
public class ScheduleMessageDeleteAndAddDTO {

    /**
     * 业务id
     */
    @NotNull(message = "业务id不能为空")
    private Long busId;

    /**
     * 通知类型
     */
    @NotNull(message = "通知类型不能为空")
    private ScheduleMessageBusTypeEnum busType;

    /**
     * 触发时间
     */
    @NotNull(message = "触发时间不能为空")
    private LocalDateTime triggerTime;
}
