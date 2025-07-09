package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * KPI考核计划数据传输对象
 */
@Data
public class KpiExamPlanDTO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 计划名称
     */
    @NotBlank
    private String name;

    /**
     * 考核期，例如：2024年第2季度 或 2024年2月
     */
    @NotBlank
    private String period;

    /**
     * 考核起始日期
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate examStartDate;

    /**
     * 考核结束日期
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate examEndDate;

    /**
     * 计划负责人，用户ids
     */
    @NotEmpty
    private List<Long> ownerIds;

    public BKpiExaminePlan transEty(Long loginId) {
        BKpiExaminePlan kpiExaminePlan = new BKpiExaminePlan(id, name, period, examStartDate, examEndDate, JacksonUtil.toJsonString(ownerIds));
        if (ObjectUtil.isNull(id)) {
            kpiExaminePlan.setCreatedAt(LocalDateTime.now());
            kpiExaminePlan.setCreatedBy(loginId);
            kpiExaminePlan.setPushStatus(KpiExaminePlanStatusEnum.UNPUBLISHED);
        } else {
            kpiExaminePlan.setUpdatedAt(LocalDateTime.now());
            kpiExaminePlan.setUpdatedBy(loginId);
        }
        return kpiExaminePlan;
    }
}