package com.ht.cloud.model.bo.unitTotal;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.bo.watch.QueryWatchTime;
import com.ht.cloud.model.enums.ReportCycleTypeEnum;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuerySatelliteUnitTotal implements Serializable {

    @NotNull(message = "开始时间" + "必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate startTime;

    @NotNull(message = "结束时间" + "必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate endTime;

    @NotNull(message = "周期类型" + "必填")
    private ReportCycleTypeEnum cycleType;

    private boolean groupByUnit;

    @NotEmpty(message = "统计条件" + "必填")
    private List<String> queryInfoList;

    public QuerySatelliteUnitTotal(LocalDate startTime, LocalDate endTime, ReportCycleTypeEnum cycleType) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.cycleType = cycleType;
    }

    public List<QuerySatelliteUnitGroup> transQueryGroup() {
        return queryInfoList.stream().map(queryInfo -> {
            String[] queryInfos = queryInfo.split(StrUtil.COMMA);
            return new QuerySatelliteUnitGroup(queryInfos[0], queryInfos[1]);

        }).collect(Collectors.toList());
    }

    public List<QueryWatchTime> splitQueryTime() {
        int cycleInterval = 1;
        List<QueryWatchTime> retList = new ArrayList<>();
        LocalDate currentDate = startTime;
        if (ReportCycleTypeEnum.WEEK.equals(this.getCycleType())) {
            while (currentDate.isBefore(endTime)) {
                LocalDate nextDateTime = currentDate.plusWeeks(cycleInterval).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                if (nextDateTime.isAfter(endTime)) {
                    retList.add(new QueryWatchTime(currentDate.atStartOfDay(), endTime.atStartOfDay()));
                    break;
                }
                retList.add(new QueryWatchTime(currentDate.atStartOfDay(), nextDateTime.atStartOfDay()));
                if (nextDateTime.getDayOfWeek().getValue() != 1) {
                    currentDate = nextDateTime.minusDays(1);
                } else {
                    currentDate = nextDateTime;
                }
            }
        } else if (ReportCycleTypeEnum.MONTH.equals(this.getCycleType())) {
            while (currentDate.isBefore(endTime)) {
                LocalDate nextDateTime = currentDate.plusMonths(cycleInterval).with(TemporalAdjusters.firstDayOfMonth());
                ;
                Period period = Period.between(currentDate, nextDateTime);
                if (period.getDays() > 0) {
                    nextDateTime = nextDateTime.minusMonths(1).with(TemporalAdjusters.lastDayOfMonth());
                }
                if (nextDateTime.isAfter(endTime)) {
                    retList.add(new QueryWatchTime(currentDate.atStartOfDay(), endTime.atStartOfDay()));
                    break;
                }
                retList.add(new QueryWatchTime(currentDate.atStartOfDay(), nextDateTime.atStartOfDay()));
                if (nextDateTime.getDayOfMonth() != 1) {
                    currentDate = nextDateTime.plusDays(1);
                } else {
                    currentDate = nextDateTime;
                }
            }
        } else {
           throw new InvalidParamException("暂不支持");
        }
        return retList;
    }


    public static void main(String[] args) {
        QuerySatelliteUnitTotal querySatelliteUnitTotal = new QuerySatelliteUnitTotal();
        querySatelliteUnitTotal.setStartTime(LocalDate.now());
        querySatelliteUnitTotal.setEndTime(LocalDate.now().plusMonths(4));
        querySatelliteUnitTotal.setCycleType(ReportCycleTypeEnum.WEEK);

        querySatelliteUnitTotal.splitQueryTime().forEach(timeRangeVO -> {
            System.out.println(timeRangeVO);
        });
    }

}
