package com.ht.cloud.model.bo.unitTotal;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BTelemetryPlan;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnitPlanDetailVo implements Serializable {

    @NotNull(message = "开始时间" + "必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间" + "必填")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     * 圈次代码
     */
    private String code;


    private Long planSeconds;

    /**
     * 遥测接收站点
     */
    private String receiveStation;

    /**
     * 值班人员
     */
    private String caretakerUser;

    /**
     * 参数数据
     */
    private List<List<Object>> dataList;

    /**
     * 错误范围
     */
    private List<UnitPlanRangeDetailVo> rangeDetailVoList;

    public UnitPlanDetailVo(LocalDateTime startTime, LocalDateTime endTime, String code, String receiveStation, String caretakerUser) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.code = code;
        this.receiveStation = receiveStation;
        this.caretakerUser = caretakerUser;
        this.dataList = new ArrayList<>();
        this.rangeDetailVoList = new ArrayList<>();
    }

    public static UnitPlanDetailVo newEty(BTelemetryPlan plan, String receiveStation, String caretakerUser) {
        UnitPlanDetailVo planDetailVo = new UnitPlanDetailVo(plan.getActualStartTime(), plan.getActualEndTime(), plan.getCode(), receiveStation, caretakerUser);
        planDetailVo.setPlanSeconds(LocalDateTimeUtil.between(planDetailVo.getStartTime(), planDetailVo.getEndTime(), ChronoUnit.SECONDS));
        return planDetailVo;
    }

}
