package com.wfms.vo.work;

import cn.hutool.core.collection.CollectionUtil;
import com.wfms.util.TimeNumberConverUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkRecordMonthTotalVo {

    /**
     * 工作时长
     */
    @ApiModelProperty(value = "工作时长总计(一位小数)")
    private BigDecimal workTimeTotal;

    @ApiModelProperty(value = "平均工时")
    private BigDecimal workTimeAvg = BigDecimal.ZERO;

    @ApiModelProperty(value = "每日详情")
    private List<WorkRecordDayTotalVo> dayDetailList;

    public WorkRecordMonthTotalVo(List<WorkRecordDayTotalVo> dayDetailList) {
        this.dayDetailList = dayDetailList;
        calcWorkTime();
    }

    public void calcWorkTime() {
//        workTimeTotal= dayDetailList.stream().mapToInt(WorkRecordDayTotalVo::getWorkTimeTotal).sum();
//        if (workTimeTotal > 0) {
//            Long dayCount = dayDetailList.stream().filter(item -> CollectionUtil.isNotEmpty(item.getDetailList())).count();
//            workTimeAvg = workTimeTotal / dayCount.doubleValue();
//        }

        // 使用workTimeMinutesTotal统计，不影响详情
        workTimeTotal = dayDetailList.stream().map(WorkRecordDayTotalVo::getWorkTimeMinutesTotal).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (workTimeTotal.compareTo(BigDecimal.ZERO) > 0) {
            Long dayCount = dayDetailList.stream().filter(item -> CollectionUtil.isNotEmpty(item.getDetailList())).count();
            workTimeAvg = workTimeTotal.divide(new BigDecimal(dayCount.doubleValue()), 3, BigDecimal.ROUND_HALF_UP);    // 除以天数保留3位小数，最终再保留一位小数
        }
        // 最终转换成小时，保留1位小数
        workTimeTotal = TimeNumberConverUtil.minutesConvertToHours(workTimeTotal);
        workTimeAvg = TimeNumberConverUtil.minutesConvertToHours(workTimeAvg);
    }

}
