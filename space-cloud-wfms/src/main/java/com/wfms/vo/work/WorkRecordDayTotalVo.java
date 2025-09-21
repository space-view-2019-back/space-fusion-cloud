package com.wfms.vo.work;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.HolidayType;
import com.wfms.enums.WorkInputType;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkRecordDayTotalVo {

    /**
     * 工作时长
     */
    @ApiModelProperty(value = "工作时长总计")
    private BigDecimal workTimeTotal;

    /**
     * 工作时长分钟数，用于总时长合计和平均计算
     */
    @ApiModelProperty(value = "工作时长分钟数总计(整数)", hidden = true)
    private BigDecimal workTimeMinutesTotal;

    /**
     * 填报类型（1 正常填写 2 补填）
     */
    @ApiModelProperty(value = "填报类型（参考枚举：WorkInputType）")
    @NotNull(message = "填报类型")
    private WorkInputType inputType;

    /**
     * 填报时间
     */
    @ApiModelProperty(value = "填报时间(YYYY-MM-DD)")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate workDate;

    @ApiModelProperty(value = "日期类型，为0表示工作日、为1节假日、为2双休日、3为调休日（上班）")
    private HolidayType dayCode;
    ;

    @ApiModelProperty(value = "填报详情")
    private List<WorkRecordDetailVo> detailList;


    public WorkRecordDayTotalVo(LocalDate workDate) {
        this.workDate = workDate;
        this.workTimeTotal = BigDecimal.ZERO;
        this.detailList = new ArrayList<>();
    }

}
