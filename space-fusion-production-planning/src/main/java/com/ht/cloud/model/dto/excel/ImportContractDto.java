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
public class ImportContractDto extends ImportPlanBaseDto {

    @Alias("*所属型号")
    @NotBlank(message = "所属型号"+"不能为空")
    private String modelId;

    @Alias("*完成形式")
    @NotBlank(message = "完成形式"+"不能为空")
    private String completionFormat;

    @Override
    public BAssessmentPlans transEty(PlanTypeEnum planType, Long loginId) {
        BAssessmentPlans assessmentPlans = transEty(planType, loginId);
        assessmentPlans.setCompletionFormat(completionFormat);
        return assessmentPlans;
    }

}
