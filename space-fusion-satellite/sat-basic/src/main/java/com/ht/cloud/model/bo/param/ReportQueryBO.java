package com.ht.cloud.model.bo.param;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.report.BatchParamAnalyzeDTO;
import com.ht.cloud.model.enums.AnalyzeTypeEnum;
import com.ht.cloud.model.enums.ReportCycleTypeEnum;
import com.ht.cloud.model.vo.TimeRangeVO;
import com.ht.cloud.model.vo.report.ParamAnalyzeVO;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class ReportQueryBO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "卫星ID必填")
    private Long satelliteId;

    @NotNull(message = "周期类型必填")
    private ReportCycleTypeEnum cycleType;

    @NotNull(message = "周期必填")
    private Integer orbitCycle;

    @NotNull(message = "开始时间必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    private Boolean delayFlag;
    @NotNull(message = "时间类型必填")
    private Integer timeType;

    @NotEmpty(message = "参数必填")
    private List<ReportParamQueryBO> paramList = new ArrayList<>();

    public ReportQueryBO(LocalDateTime startTime, LocalDateTime endTime, ReportCycleTypeEnum cycleType) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.cycleType = cycleType;
    }

    public BatchParamAnalyzeDTO convert() {
        List<ParamAnalyzeVO> paramAnalyzeVOList = new ArrayList<>();
        for (int i = 0, len = this.paramList.size(); i < len; i++) {
            ReportParamQueryBO reportParamQueryBO = this.paramList.get(i);
            ParamAnalyzeVO analyzeVO = ParamAnalyzeVO.builder()
                    .id((long) i)
                    .mainParam(reportParamQueryBO.transConditionalParam())
                    .relatedParams(reportParamQueryBO.getJoinParamList().stream().map(ReportParamQueryBO::transConditionalParam).collect(Collectors.toList()))
                    .analyzeType(AnalyzeTypeEnum.getEnumByType(reportParamQueryBO.getTotalType().getType()))
                    .build();
            paramAnalyzeVOList.add(analyzeVO);
        }

        return BatchParamAnalyzeDTO.builder()
                .satelliteId(this.satelliteId)
                .dateFmt(this.getCycleType().getTimeFmt())
                .analyzeTimeList(splitQueryTime())
                .paramAnalyzeList(paramAnalyzeVOList)
                .build();
    }

    private List<TimeRangeVO> splitQueryTime() {
        List<TimeRangeVO> retList = new ArrayList<>();
        int splitIdx = this.getOrbitCycle();
        if (ReportCycleTypeEnum.ORBIT.equals(this.getCycleType())) {
            long betweenSize = LocalDateTimeUtil.between(this.getStartTime(), this.getEndTime(), ChronoUnit.MINUTES) / splitIdx;
            for (int index = 0; index <= betweenSize; index++) {
                retList.add(new TimeRangeVO(this.getStartTime().plusMinutes((long) index * splitIdx), this.getStartTime().plusMinutes((long) (index + 1) * splitIdx)));
            }
        } else if (ReportCycleTypeEnum.DAY.equals(this.getCycleType())) {
            long betweenSize = LocalDateTimeUtil.between(this.getStartTime(), this.getEndTime(), ChronoUnit.DAYS) / splitIdx;
            LocalDateTime startTime = LocalDateTimeUtil.beginOfDay(this.getStartTime());
            for (int index = 0; index <= betweenSize; index++) {
                retList.add(new TimeRangeVO(startTime.plusDays((long) index * splitIdx), startTime.plusDays((index + splitIdx))));
            }
        } else if (ReportCycleTypeEnum.MONTH.equals(this.getCycleType())) {
            long betweenSize = LocalDateTimeUtil.between(this.getStartTime(), this.getEndTime(), ChronoUnit.MONTHS) / splitIdx;
            LocalDateTime startTime = LocalDateTimeUtil.parse(LocalDateTimeUtil.format(this.getStartTime(), DatePattern.NORM_MONTH_PATTERN), DatePattern.NORM_MONTH_PATTERN);
            for (int index = 0; index <= betweenSize; index++) {
                LocalDateTime checkEndTime = startTime.plusMonths((index + splitIdx));
                LocalDateTime endTime = this.getEndTime().isBefore(checkEndTime) ? this.getEndTime() : checkEndTime;
                if (index == 0) {
                    retList.add(new TimeRangeVO(this.getStartTime(), endTime));
                } else {
                    retList.add(new TimeRangeVO(startTime.plusMonths((long) index * splitIdx), endTime));
                }

            }
        }
        return retList;
    }

}
