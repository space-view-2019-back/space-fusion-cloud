package com.ht.cloud.model.entity;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.ht.cloud.model.bo.plan.EqualPlanBO;
import com.ht.cloud.model.dto.plan.AdjustPlanDTO;
import com.ht.cloud.model.enums.PlanDelayType;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 统一考核计划主表
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("b_assessment_plans")
public class BAssessmentPlans implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 唯一ID (主键)
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计划类型 (CONTRACT, ANNUAL, MONTHLY, AEROSPACE, DEPARTMENT)
     */
    private PlanTypeEnum planType;

    /**
     * 父节点ID (外键, 关联本表的id, 用于月度关联年度等)
     */
    private Long parentId;

    /**
     * 计划内容
     */
    private String planContent;

    /**
     * 计划开始时间
     */
    private LocalDate startDate;

    /**
     * 计划结束时间
     */
    private LocalDate endDate;


    /**
     * 完成时的开始时间
     */
    private LocalDate completeStartDate;

    /**
     * 完成时的结束时间
     */
    private LocalDate completeEndDate;


    /**
     * 推迟原因分类
     */
    private PlanDelayType delayType;

    /**
     * 推迟原因的具体描述
     */
    private String delayDesc;

    /**
     * 计划状态 (NOT_STARTED, IN_PROGRESS, COMPLETED_ON_TIME, COMPLETED_LATE, OVERDUE)
     */
    private PlanStatusEnum status;

    /**
     * 责任人ID
     */
    private Long responsiblePersonId;

    /**
     * 责任人ID
     */
    @TableField(exist = false)
    private String responsiblePersonIdTemp;

    /**
     * 责任部门ID
     */
    private Long responsibleDepartmentId;

    /**
     * 型号代号 (合同/年度/月度节点使用)
     */
    private Long modelId;

    /**
     * 完成形式 (合同/年度/月度节点使用)
     */
    private String completionFormat;

    /**
     * 研制阶段 (年度/月度节点使用)
     */
    private String developmentStage;

    /**
     * 输入条件 (年度/月度节点使用)
     */
    private String inputConditions;

    /**
     * 所属项目/项目组 (宇航/部门计划使用)
     */
    private String projectInfo;

    /**
     * 计划标签 (例如: 考核/调度, 专业室/项目组)
     */
    private String planLabel;

    /**
     * 专业组(例如: 热控)
     */
    private String devGroup;


    /**
     * 计划级别 (部门管理专用, 例如: 公司级/部门级)
     */
    private String planLevel;

    /**
     * 逾期原因
     */
    private String overdueReason;

    /**
     * 删除标识 (软删除)
     */
    private DeleteFlagEnum delFlag;

    /**
     * 完成校对人ID
     */
    private Long completionApproveId;

    /**
     * 更新校对人ID
     */
    private Long updateApproveId;

    /**
     * 删除校对人ID
     */
    private Long deleteApproveId;

    /**
     * 调整校对人ID
     */
    private Long adjustApproveId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 最后更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 最后更新人
     */
    private Long updatedBy;

    /**
     * 审批Id
     */
    private Long processId;

    /**
     * 任务下发后，锁定任务，要删除必须走流程
     */
    private boolean dataLock;

    /**
     * 流程处理中的标志
     */
    private boolean processLock;

    /**
     * 流程类型
     */
    private ProcessTypeEnum processType;

    /**
     * 审批状态
     */
    private SfProcessStatusEnum processStatus;

    /**
     * 逾期时间（分钟），如果未逾期，则是0
     */
    private Integer overdueMinute;

    /**
     * 最后一条日志的ID
     */
    private Long lastLogId;

    /**
     * 处理用户ID
     */
    @TableField(exist = false)
    private Long handleUserId;

    /**
     * 审批地址
     */
    @TableField(exist = false)
    private String applyUrl;

    /**
     * 型号名称
     */
    @TableField(exist = false)
    private String modelName;

    @TableField(exist = false)
    private String lastLog;

    @TableField(exist = false)
    private Object handleObj;

    @TableField(exist = false)
    private List<SfProcessNodeVo> processNodeVos;

    public BAssessmentPlans(Long id, PlanTypeEnum planType, Long parentId, String planContent, LocalDate startDate, LocalDate endDate, Long responsiblePersonId, Long responsibleDepartmentId, Long modelId, String completionFormat, String developmentStage, String inputConditions, String projectInfo, String planLabel, String planLevel, Long completionApproveId) {
        this.id = id;
        this.planType = planType;
        this.parentId = parentId;
        this.planContent = planContent;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = PlanStatusEnum.NOT_STARTED;
        this.responsiblePersonId = responsiblePersonId;
        this.responsibleDepartmentId = responsibleDepartmentId;
        this.modelId = modelId;
        this.completionFormat = completionFormat;
        this.developmentStage = developmentStage;
        this.inputConditions = inputConditions;
        this.projectInfo = projectInfo;
        this.planLabel = planLabel;
        this.planLevel = planLevel;
        this.delFlag = DeleteFlagEnum.NORMAL;
        this.completionApproveId = completionApproveId;
    }


    public BAssessmentPlans(Long loginId, PlanTypeEnum planType, String planContent, LocalDate startDate, LocalDate endDate) {
        this.id = IdUtil.getSnowflakeNextId();
        this.planType = planType;
        this.planContent = planContent;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = PlanStatusEnum.NOT_STARTED;
        this.delFlag = DeleteFlagEnum.NORMAL;
        this.createdAt = LocalDateTime.now();
        this.createdBy = loginId;
        this.handleUserId = loginId;
    }

    public List<EqualPlanBO> equalPlanBos(Map<Long, UserBasicInfoVo> userBasicInfoVoMap, Map<Long, String> userDeptInfo) {
        return List.of(EqualPlanBO.make("计划内容", planContent),
                EqualPlanBO.make("计划开始时间", LocalDateTimeUtil.formatNormal(startDate) ),
                EqualPlanBO.make("计划结束时间", LocalDateTimeUtil.formatNormal(endDate) ),
                EqualPlanBO.make("责任人", userBasicInfoVoMap.get(responsiblePersonId).getNickname()),
                EqualPlanBO.make("责任部门", userDeptInfo.get(responsibleDepartmentId)),
                EqualPlanBO.make("完成形式", completionFormat),
                EqualPlanBO.make("研制阶段", developmentStage),
                EqualPlanBO.make("输入条件", inputConditions),
                EqualPlanBO.make("所属项目", projectInfo),
                EqualPlanBO.make("专业室", planLabel),
                EqualPlanBO.make("专业组", devGroup),
                EqualPlanBO.make("计划级别", planLevel)
        );
    }

}
