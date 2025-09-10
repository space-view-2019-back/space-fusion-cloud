package com.ht.cloud.model.dto.plan;

import cn.hutool.core.annotation.Alias;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.config.valid.ValidPlan;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.entity.SAssessmentPlansLogs;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;


@Data
@NoArgsConstructor
public class ImportPlanDto {

    @Alias("*所属型号")
    @NotBlank(message = "所属型号"+"不能为空")
    public String modelId;

    @Alias("*合同节点")
    @NotBlank(message = "计划开始时间"+"合同节点")
    public String contractNode;

    @Alias("年度节点")
    public String yearNode;

    @Alias("*计划内容")
    @NotBlank(message = "计划内容"+"不能为空")
    public String planContent;

    @Alias("*责任人")
    @NotBlank(message = "责任人"+"不能为空")
    public String responsiblePersonId;

    @Alias("*责任部门")
    @NotBlank(message = "责任部门"+"不能为空")
    public String responsibleDepartmentId;

    @Alias("*研制阶段")
    @NotBlank(message = "研制阶段"+"不能为空")
    public String developmentStage;

    @Alias("*输入条件")
    @NotBlank(message = "输入条件"+"不能为空")
    public String inputConditions;

    @Alias("*完成形式")
    @NotBlank(message = "完成形式"+"不能为空")
    public String completionFormat;

    @Alias("*完成校对人")
    @NotBlank(message = "完成校对人"+"不能为空")
    public String completionApproveId;

    @Alias("添加校对人")
    @NotBlank(message = "添加校对人"+"不能为空")
    public String addApproveId;

    @Alias("*计划开始时间")
    @NotBlank(message = "计划开始时间"+"不能为空")
    public String startDate;

    @Alias("*计划结束时间")
    @NotBlank(message = "计划结束时间"+"不能为空")
    public String endDate;


    public BAssessmentPlans transEty(PlanTypeEnum planType,Long loginId) {
        BAssessmentPlans assessmentPlans = new BAssessmentPlans(IdUtil.getSnowflakeNextId(),planType,null,planContent,
                LocalDateTimeUtil.parseDate(startDate,DatePattern.NORM_DATETIME_PATTERN) ,
                LocalDateTimeUtil.parseDate(endDate,DatePattern.NORM_DATETIME_PATTERN),
                null,null,null
                ,completionFormat,developmentStage,inputConditions,StrUtil.EMPTY,StrUtil.EMPTY, StrUtil.EMPTY,null);
        assessmentPlans.setCreatedBy(loginId);
        assessmentPlans.setCreatedAt(LocalDateTime.now());
        assessmentPlans.setHandleUserId(loginId);
        return assessmentPlans;
    }

}
