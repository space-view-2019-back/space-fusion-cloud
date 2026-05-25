package com.ht.cloud.model.dto.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportParamAnalyzeDTO {

    /**
     * 报表ID
     */
    private Long reportId;

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 时间分割
     */
    private List<ReportParamTimeRangeDTO> paramTimeRanges;

    /**
     * 遥测参数分析条件
     */
    private List<ReportParamInfoVO> paramAnalyzeList;
}
