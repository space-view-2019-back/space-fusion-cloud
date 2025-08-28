package com.ht.cloud.model.bo.unitTotal;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.bo.watch.QueryWatchParam;
import com.ht.cloud.model.bo.watch.QueryWatchTime;
import com.ht.cloud.model.enums.ReportCycleTypeEnum;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuerySatUnitTotalDetail implements Serializable {

    @NotNull(message = "开始时间" + "必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate startTime;

    @NotNull(message = "结束时间" + "必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate endTime;

    @NotNull(message = "周期类型" + "必填")
    private ReportCycleTypeEnum cycleType;

    @NotNull(message = "统计周期" + "必填")
    private Integer cycleInterval;

    @NotNull(message = "规则ID" + "必填")
    private Long ruleId;

    @NotNull(message = "时间点" + "必填")
    private String curTime;

    @NotEmpty(message = "圈次ID信息" + "必填")
    private List<Long> planIds;

    public QueryWatchTime queryEty(Long satelliteId) {
        QueryWatchTime queryWatchTime = new QueryWatchTime(startTime.atStartOfDay(), endTime.atStartOfDay());
        queryWatchTime.getWatchParamMap().put(satelliteId, Arrays.asList(QueryWatchParam.makeQueryDetail(ruleId, planIds)));
        return queryWatchTime;
    }

}