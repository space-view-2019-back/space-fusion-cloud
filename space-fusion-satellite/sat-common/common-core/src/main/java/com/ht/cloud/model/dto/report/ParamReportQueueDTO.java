package com.ht.cloud.model.dto.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParamReportQueueDTO {

    /**
     * 卫星ID
     */
    @NotNull(message = "卫星ID必填")
    private Long satelliteId;

    /**
     * 报表参数明细列表，至少选择一个参数
     */
    @NotEmpty(message = "参数必填")
    private List<ParamReportDtlDTO> paramReportDtls = new ArrayList<>();

    /**
     * 多时间区间列表，批次或多区间报表时使用，至少选择一个时间区间
     */
    @NotEmpty(message = "时间区间必填")
    private List<ReportParamTimeRangeDTO> timeRanges = new ArrayList<>();

    /**
     * 单个时间范围，单星报表或默认查询时间范围使用
     */
    @NotNull(message = "时间范围必填")
    private ReportParamTimeRangeDTO timeRange;

    /**
     * 规划类型：1-批次，0-单星
     */
    @NotNull(message = "规划类型，1-批次 | 0-单星")
    private Integer reportType;

    /**
     * 报表名称，用于说明本次报表生成任务的用途
     */
    @NotBlank(message = "报表名称必填")
    private String reportName;

    /**
     * 报表描述，用于说明本次报表生成任务的备注
     */
    @NotBlank(message = "报表描述必填")
    private String reportDesc;

    /**
     * 批次卫星ID列表，批次报表时使用
     */
    private Set<Long> batchSatelliteIds;

    public boolean singleSate(){
        return reportType == 0;
    }
}
