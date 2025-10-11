package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.ExamProcessNodeEnum;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.sf.core.exception.InvalidParamException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * KPI考核计划流程数据传输对象
 */
@Data
public class KpiExamPlanProcessDTO {

    /**
     * 考核计划ID
     */
    @NotNull(message = "考核计划ID不能为空")
    private Long examPlanId;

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
     * 发布时间
     */
    @NotNull(message = "发布时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime pushTime;

    /**
     *  考核范围列表
     */
    @NotEmpty
    private List<KpiExamPlanProcessDetailDTO> examPlanDetails;

    public List<BKpiExamineProcess> transEntity(){
            return examPlanDetails.stream().map(item->item.transEntity(examPlanId)).toList();
    }

    /**
     * 校验方法
     */
    public void valid() {
        if (commentStartDate.isAfter(commentEndDate)) {
            throw new InvalidParamException("评估开始时间不能大于结束时间");
        }
        if (pushTime.isBefore(commentStartDate.atStartOfDay())) {
            throw new InvalidParamException("发布时间不能早于开始时间");
        }
        // 校验examPlanDetails sort是1只能是自评，2及以上不能是自评
        for (KpiExamPlanProcessDetailDTO detail : examPlanDetails) {
            if (detail.getSort() == 1 && detail.getNodeType() != ExamProcessNodeEnum.SELF_EVALUATION) {
                throw new InvalidParamException("第一个节点只能是自评");
            }
            if (detail.getSort() > 1 && detail.getNodeType() == ExamProcessNodeEnum.SELF_EVALUATION) {
                throw new InvalidParamException("第二个节点及以上不能是自评");
            }
        }
    }
}