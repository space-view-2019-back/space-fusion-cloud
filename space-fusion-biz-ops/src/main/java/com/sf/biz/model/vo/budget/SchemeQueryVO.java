package com.sf.biz.model.vo.budget;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.entity.RReceivableSchemeNode;
import com.sf.biz.util.CalcUtil;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemeQueryVO {

    /**
     * ID
     */
    private Long id;

    /**
     * 计划名称
     */
    private String schemeName;

    /**
     * 计划JSON
     */
    private String schemeJson;
    /**
     * 项目预算模板ID（b_budget_template.id）
     */
    private Long budgetTemplateId;

    /**
     * 项目预算模板名称
     */
    private String templateName;

    /**
     * 项目ID
     */
    protected Long projectId;

    /**
     * 预算年度
     */
    private Integer budgetYear;

    /**
     * 数据口径：1-项目预算，2-部门/归口预算
     */
    private Integer dataScope;


    /**
     * 最后更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 最后更新人
     */
    private Long updatedBy;

    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 请求ID
     */
    private Long requestId;

    /**
     * 流程ID
     */
    private Long processId;

    /**
     * 审批状态
     */
    private SfProcessStatusEnum processStatus;

    /**
     * 流程锁定
     */
    private boolean processLock;

}
