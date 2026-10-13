package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 构型基础参数列表查询 DTO
 * <p>
 * 时间字段均为可选，用于按数据更新时间（updateTime）条件过滤
 * </p>
 */
@Data
@NoArgsConstructor
public class QueryFormationParamListDTO {

    /**
     * 数据更新时间范围-开始（含）
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 数据更新时间范围-结束（含）
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;
}
