package com.ht.cloud.model.dto.plan;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.config.valid.ValidPlan;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.entity.SAssessmentPlansLogs;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.NotBlank;

import java.time.LocalDate;


@Data
public class AddPlanLogsDto {

    /**
     * 计划ID
     */
    @NotNull
    private Long planId;

    /**
     * 描述
     */
    @NotBlank
    private String planDesc;

    /**
     * 计划时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate planDate;

    public SAssessmentPlansLogs transEty(BAssessmentPlans assessmentPlans, Long loginId) {
        return  new SAssessmentPlansLogs(planId,planDesc,assessmentPlans.getStatus(),planDate,loginId);
    }
}
