package com.ht.cloud.model.dto.excel;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanTypeEnum;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class ImportMonthlyDto extends ImportPlanBaseDto {

    @Alias("*所属型号")
    @NotBlank(message = "所属型号"+"不能为空")
    private String modelId;

    @Alias("年度节点")
    public String yearNode;

    @Alias("*研制阶段")
    @NotBlank(message = "研制阶段"+"不能为空")
    private String developmentStage;

    @Alias("*输入条件")
    @NotBlank(message = "输入条件"+"不能为空")
    private String inputConditions;

    @Alias("*完成形式")
    @NotBlank(message = "完成形式"+"不能为空")
    private String completionFormat;

    @Alias("*创建校对人")
    @NotBlank(message = "创建校对人"+"不能为空")
    public String addApproveId;

    @Override
    public BAssessmentPlans transEty(PlanTypeEnum planType, Long loginId) {
        BAssessmentPlans assessmentPlans = transEtyIng(planType,loginId);
        assessmentPlans.setCompletionFormat(completionFormat);
        assessmentPlans.setInputConditions(inputConditions);
        assessmentPlans.setDevelopmentStage(developmentStage);
        return assessmentPlans;
    }

}
