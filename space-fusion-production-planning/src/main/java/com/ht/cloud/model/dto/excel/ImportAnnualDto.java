package com.ht.cloud.model.dto.excel;

import cn.hutool.core.annotation.Alias;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;



@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class ImportAnnualDto extends ImportPlanBaseDto {

    @Alias("*所属型号")
    @NotBlank(message = "所属型号"+"不能为空")
    private String modelId;

    @Alias("*合同节点")
    @NotBlank(message = "计划开始时间"+"合同节点")
    private String contractNode;

    @Alias("*研制阶段")
    @NotBlank(message = "研制阶段"+"不能为空")
    private String developmentStage;

    @Alias("*输入条件")
    @NotBlank(message = "输入条件"+"不能为空")
    private String inputConditions;

    @Alias("*完成形式")
    @NotBlank(message = "完成形式"+"不能为空")
    private String completionFormat;

    @Override
    public BAssessmentPlans transEty(PlanTypeEnum planType, Long loginId) {
        BAssessmentPlans assessmentPlans = transEtyIng(planType,loginId);
        assessmentPlans.setCompletionFormat(completionFormat);
        assessmentPlans.setInputConditions(inputConditions);
        assessmentPlans.setDevelopmentStage(developmentStage);
        return assessmentPlans;
    }
}
