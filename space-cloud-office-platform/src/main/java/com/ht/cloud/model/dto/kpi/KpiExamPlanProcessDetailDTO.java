package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.ExamProcessNodeEnum;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.NonNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * KPI考核计划流程数据传输对象
 */
@Data
public class KpiExamPlanProcessDetailDTO {

    /**
     * 流程ID
     */
    private Long id;
    /**
     * 序号
     */
    @NotNull
    private Integer sort;

    /**
     * 节点类型（0：自评  | 1：上级评价  | 2：部门负责人）
     */
    @NotNull
    private ExamProcessNodeEnum nodeType;

    /**
     * 节点配置（1 直属上级）
     */
    private Integer nodeCfg;

    /**
     * 权重
     */
    @NotNull
    private BigDecimal weight;

    public BKpiExamineProcess transEntity(Long examPlanId){
            return new BKpiExamineProcess(id, examPlanId, sort, nodeType, nodeCfg, weight);
    }

}