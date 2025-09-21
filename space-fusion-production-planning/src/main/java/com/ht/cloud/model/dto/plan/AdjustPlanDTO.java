package com.ht.cloud.model.dto.plan;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class AdjustPlanDTO {

    /**
     * 计划ID
     */
    @NotNull(message = "计划ID"+"必填")
    public Long id;
    /**
     * 调整原因
     */
    @NotNull
    protected String description;

    /**
     * 调整开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    @NotNull
    protected LocalDate startDate;

    /**
     * 调整完成时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    @NotNull
    protected LocalDate endDate;

    /**
     * 审批节点信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

    public void initDescription(){
//        nodeVos.getFirst().setDescription( String.format("时间调整:%s至%s <br /> ,原因: %s", LocalDateTimeUtil.formatNormal(startDate), LocalDateTimeUtil.formatNormal(endDate), description));
        nodeVos.getFirst().setDescription( String.format("时间调整:%s至%s", LocalDateTimeUtil.formatNormal(startDate), LocalDateTimeUtil.formatNormal(endDate)));
    }


}
