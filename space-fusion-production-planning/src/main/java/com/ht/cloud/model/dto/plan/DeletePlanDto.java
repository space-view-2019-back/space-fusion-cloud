package com.ht.cloud.model.dto.plan;

import com.ht.cloud.config.valid.ValidPlan;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.util.List;


@Data
public class DeletePlanDto {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 审批信息
     */
    private List<SfProcessNodeVo> nodeVos;
}
