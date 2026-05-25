package com.ht.cloud.model.dto.report;

import com.ht.cloud.model.vo.TimeRangeVO;
import com.ht.cloud.model.vo.report.ParamAnalyzeVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 遥测参数批量分析条件
 * @author: JiachengLai
 * @create: 2023-08-04
 **/

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchParamAnalyzeDTO {


    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 时间分割
     */
    private List<TimeRangeVO> analyzeTimeList;

    /**
     * 时间格式
     */
    private String dateFmt;

    /**
     * 遥测参数分析条件
     */
    private List<ParamAnalyzeVO> paramAnalyzeList;
}
