package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 查询会议室时间段锁定列表DTO
 */
@Data
@NoArgsConstructor
public class QueryLockPeriodDTO {

    /**
     * 会议室ID列表（可选，不传则查所有会议室）
     */
    private List<Long> meetingRoomIdList;

    /**
     * 查询开始时间（必填）
     */
    @NotNull(message = "查询开始时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 查询结束时间（必填）
     */
    @NotNull(message = "查询结束时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;
}