package com.ht.cloud.model.dto.plan;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.config.valid.ValidPlan;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 计划数据传输对象 (用于CUD操作: Create, Update)
 * 应用了自定义的 @ValidPlan 注解来实现条件校验
 */
@Data
@ValidPlan
public class SavePlanDto {
    // --- 所有计划类型通用的核心字段 ---
    private Long id;
    /**
     * 计划类型
     */
    @NotNull(message = "计划类型不能为空")
    private PlanTypeEnum planType;

    /**
     * 计划内容
     */
    @NotBlank(message = "计划内容不能为空")
    private String planContent;

    /**
     * 计划开始时间
     */
    @NotNull(message = "计划开始时间不能为空")
    private LocalDate startDate;

    /**
     * 计划结束时间
     */
    @NotNull(message = "计划结束时间不能为空")
    private LocalDate endDate;

    /**
     * 责任人
     */
    @NotNull(message = "责任人不能为空")
    private Long responsiblePersonId;

    /**
     * 责任部门ID
     */
    @NotNull(message = "责任部门ID不能为空")
    private Long responsibleDepartmentId;

    /**
     * 完成校对人ID
     */
    @NotNull(message = "完成校对人ID不能为空")
    private Long completionApproveId;

    // --- 特定计划类型需要的字段 ---
    /**
     * 父节点ID (例如：月度计划关联的年度计划ID)
     */
    private Long parentId;

    /**
     * 所属型号
     */
    private Long modelId;

    /**
     * 完成形式
     */
    private String completionFormat;

    /**
     * 研制阶段
     */
    private String developmentStage;

    /**
     * 输入条件
     */
    private String inputConditions;

    /**
     * 所属项目/项目组
     */
    private String projectInfo;

    /**
     * 专业室
     */
    private String planLabel;

    /**
     * 专业组
     */
    private String devGroup;

    /**
     * 计划级别 (公司级/部门级)
     */
    private String planLevel;

    /**
     * 审批信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;


    public BAssessmentPlans transEty(Long loginId) {
        BAssessmentPlans assessmentPlans = new BAssessmentPlans(id,planType,parentId,planContent,startDate,endDate,responsiblePersonId,responsibleDepartmentId,modelId,completionFormat,developmentStage,inputConditions,projectInfo,planLabel,planLevel,completionApproveId);
        assessmentPlans.setDevGroup(devGroup);
        if(ObjectUtil.isNotNull(id)){
            assessmentPlans.setUpdatedBy(loginId);
            assessmentPlans.setUpdatedAt(LocalDateTime.now());
        }else {
            assessmentPlans.setCreatedBy(loginId);
            assessmentPlans.setCreatedAt(LocalDateTime.now());
        }
        assessmentPlans.setHandleUserId(loginId);
        return assessmentPlans;
    }
}
