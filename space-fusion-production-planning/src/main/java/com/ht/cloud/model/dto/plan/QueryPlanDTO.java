package com.ht.cloud.model.dto.plan;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.config.valid.ValidPlan;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.model.enums.PlanStatusEnum;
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
public class QueryPlanDTO extends Page<BAssessmentPlans> {

    /**
     * 计划类型
     */
    private PlanTypeEnum planType;

    /**
     * 计划内容
     */
    private String planContent;

    /**
     * 计划开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate startDate;

    /**
     * 计划结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate endDate;

    /**
     * 责任人
     */
    private Long responsiblePersonId;

    /**
     * 责任部门ID
     */
    private Long responsibleDepartmentId;

    /**
     * 所属项目/项目组
     */
    private String projectInfo;

    /**
     * 计划标签 (考核/调度 或 专业室/项目组)
     */
    private String planLabel;

    /**
     * 计划级别 (公司级/部门级)
     */
    private String planLevel;

    /**
     * 型号ID
     */
    private  Long modelId;

    /**
     * 计划状态
     */
    private List<PlanStatusEnum> statusList;

    /**
     * 用户ID
     */
    @JsonIgnore
    private Long loginId;

    private boolean center;

    private Long handleUserId;

}



