package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * KPI考核计划数据编辑传输对象
 */
@Data
public class KpiExamPlanEditDTO {

    /**
     * 主键id
     */
    @NotNull(message = "考核计划ID不能为空")
    private Long id;

    /**
     * 评估开始时间
     */
    @NotNull(message = "评估开始时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate commentStartDate;

    /**
     * 评估结束时间
     */
    @NotNull(message = "评估结束时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDate commentEndDate;

    /**
     * 用户id，前端不传
     */
    private Long userId;

    /**
     * 校验方法
     */
    public void valid() {
        if (commentStartDate.isAfter(commentEndDate)) {
            throw new InvalidParamException("评估开始时间不能大于结束时间");
        }
    }
}