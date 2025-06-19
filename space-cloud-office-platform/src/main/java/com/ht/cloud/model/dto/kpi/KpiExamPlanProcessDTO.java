package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * KPI考核计划流程数据传输对象
 */
@Data
public class KpiExamPlanProcessDTO {

    /**
     * 考核计划ID
     */
    @NotNull
    private Long examPlanId;

    /**
     * 评估开始时间
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate commentStartDate;

    /**
     * 评估结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate commentEndDate;

    /**
     * 发布时间（HH:SS）,15分值 为一间隔，不能小于当前时间，向后取间隔
     */
    @NotBlank
    @Pattern(regexp = "^(?:[01]?\\d|2[0-3]):([0-5]?\\d)$")
    private String pushTime;

    /**
     *  考核范围列表
     */
    @NotEmpty
    private List<KpiExamPlanProcessDetailDTO> examPlanDetails;

    public List<BKpiExamineProcess> transEntity(){
            return examPlanDetails.stream().map(item->item.transEntity(examPlanId)).toList();
    }

}