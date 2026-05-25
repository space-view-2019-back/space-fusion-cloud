package com.ht.cloud.model.dto.report;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;


@Data
public class ReportParamTimeRangeDTO {

    /**
     * 统计开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate startTime;

    /**
     * 统计结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate endTime;

    @Override
    public String toString() {
        return "TimeRangeVO{" +
                "startTime=" + LocalDateTimeUtil.formatNormal(startTime) +
                ", endTime=" + LocalDateTimeUtil.formatNormal(endTime) +
                '}';
    }
}
