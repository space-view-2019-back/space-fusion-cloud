package com.ht.cloud.model.dto.orekitCalc;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 基于指定日期查询 TLE 时间窗口的请求DTO。
 * <p>
 * 程序仅使用日期中的年份和月份：取上个月最后一周中 tle_time 最晚的一条 TLE，
 * 以当月1日为起点、起点+35天为终点，计算地影周期窗口列表。
 * 日期中的"日"不影响计算结果，传当月任意一天均可。
 * </p>
 */
@Data
public class TleWindowQueryDTO {

    /**
     * 卫星ID
     */
    @NotNull(message = "卫星ID不能为空")
    private Long satelliteId;

    /**
     * 查询日期，仅年月参与计算，日不限（格式：yyyy-MM-dd）
     */
    @NotNull(message = "查询日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;
}
