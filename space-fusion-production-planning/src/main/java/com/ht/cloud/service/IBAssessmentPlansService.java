package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.plan.AdjustPlanDTO;
import com.ht.cloud.model.dto.plan.CompletePlanDTO;
import com.ht.cloud.model.dto.plan.QueryPlanDTO;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 统一考核计划主表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
public interface IBAssessmentPlansService extends IService<BAssessmentPlans> {

    void notifyDelayUser(PlanTypeEnum type, LocalDate date, boolean overdue);

    void sendCardInfo(List<BAssessmentPlans> assessmentPlansList, PlanStatusEnum planStatus);

    void generateCallBack(BAssessmentPlans assessmentPlan, AdjustPlanDTO adjustPlanDTO);

    void generateCallBack(BAssessmentPlans assessmentPlan, CompletePlanDTO completePlanDTO);

    void generateCallBack(BAssessmentPlans assessmentPlan, ProcessTypeEnum processType, List<SfProcessNodeVo> nodeVos);

    Page<BAssessmentPlans> listPage(@Valid QueryPlanDTO dataInfo);

    void setOverdueData(LocalDate now);

    void saveExcelList(List<BAssessmentPlans> assessmentPlansList);
}
