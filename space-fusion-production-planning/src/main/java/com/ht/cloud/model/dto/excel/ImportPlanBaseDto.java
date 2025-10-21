package com.ht.cloud.model.dto.excel;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
public class ImportPlanBaseDto {

    @Alias("*计划内容")
    @NotBlank(message = "计划内容"+"不能为空")
    protected String planContent;

    @Alias("*责任人")
    @NotBlank(message = "责任人"+"不能为空")
    protected String responsiblePersonId;

    @Alias("*责任部门")
    @NotBlank(message = "责任部门"+"不能为空")
    protected String responsibleDepartmentId;

    @Alias("*完成校对人")
    @NotBlank(message = "完成校对人"+"不能为空")
    protected String completionApproveId;

    @Alias("*计划开始时间")
    @NotBlank(message = "计划开始时间"+"不能为空")
    @Pattern(
            regexp = "^(\\d{4})-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01]) (?:[01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$",
            message = "时间格式必须为 yyyy-MM-dd HH:mm:ss"
    )
    protected String startDate;

    @Alias("*计划结束时间")
    @NotBlank(message = "计划结束时间"+"不能为空")
    @Pattern(
            regexp = "^(\\d{4})-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01]) (?:[01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$",
            message = "时间格式必须为 yyyy-MM-dd HH:mm:ss"
    )
    protected String endDate;

    @Alias("*完成形式")
    @NotBlank(message = "完成形式"+"不能为空")
    private String completionFormat;

    protected BAssessmentPlans transEtyIng(PlanTypeEnum planType, Long loginId) {
        BAssessmentPlans plans =   new BAssessmentPlans(loginId,planType,planContent,
                LocalDateTimeUtil.parseDate(startDate, DatePattern.NORM_DATETIME_PATTERN) ,
                LocalDateTimeUtil.parseDate(endDate,DatePattern.NORM_DATETIME_PATTERN));
        plans.setCompletionFormat(completionFormat);
        return plans;
    }

    public BAssessmentPlans transEty(PlanTypeEnum planType, Long loginId) {
        return null;
    }

}
