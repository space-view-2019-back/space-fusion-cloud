package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.TimeTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryParamDataDTO {

    /**
     * 参数ID数组
     */
    private List<Long> paramIdList;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     * 查询类型
     */
    private TimeTypeEnum timeType = TimeTypeEnum.SATELLITE_TIME;

    public QueryParamDataDTO(List<Long> paramIdList, LocalDateTime startTime, LocalDateTime endTime) {
        this.paramIdList = paramIdList;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public static QueryParamDataDTO  makeQuery(List<Long> paramIdList, LocalDateTime startTime, LocalDateTime endTime) {
        return new QueryParamDataDTO(paramIdList, startTime, endTime);
    }
}
