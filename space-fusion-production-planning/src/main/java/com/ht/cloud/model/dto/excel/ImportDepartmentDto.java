package com.ht.cloud.model.dto.excel;

import cn.hutool.core.annotation.Alias;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanTypeEnum;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class ImportDepartmentDto extends ImportPlanBaseDto {

    @Alias("*所属项目")
    @NotBlank(message = "所属项目"+"不能为空")
    private String projectInfo;

    @Alias("*计划级别")
    @NotBlank(message = "计划级别"+"不能为空")
    private String planLevel;

    @Alias("*专业室")
    @NotBlank(message = "专业室"+"不能为空")
    private String planLabel;

    @Alias("*专业组")
    @NotBlank(message = "专业组"+"不能为空")
    private String devGroup;

    @Override
    public BAssessmentPlans transEty(PlanTypeEnum planType, Long loginId) {
        BAssessmentPlans assessmentPlans = transEtyIng(planType,loginId);
        assessmentPlans.setProjectInfo(projectInfo);
        assessmentPlans.setPlanLabel(planLabel);
        assessmentPlans.setDevGroup(planLabel);
        assessmentPlans.setPlanLevel(planLevel);
        return assessmentPlans;
    }

}
