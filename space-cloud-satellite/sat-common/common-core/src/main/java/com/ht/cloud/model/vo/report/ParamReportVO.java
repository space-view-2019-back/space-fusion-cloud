package com.ht.cloud.model.vo.report;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.List;

/**
 * @program: sat-manager-cloud-per
 * @description: 前端路由对象
 * @author: JiachengLai
 * @create: 2022-06-28
 **/

@Data
@NoArgsConstructor
public class ParamReportVO {
    /**
     * 时间
     */
    private String time;

    /**
     * 最后值
     */
    private Double totalCount;

    /**
     * 最小值 ;
     */
    private Double min;

    /**
     * 最大值
     */
    private Double max;

    /**
     * 平均值
     */
    private Double avg;

    /**
     * 统计信息
     */
    private String countInfo;


    public List<Double> rangValues() {
        return Arrays.asList(max, min, avg);
    }

    public ParamReportVO(Double min, Double max, Double avg) {
        this.min = min;
        this.max = max;
        this.avg = avg;
    }

    public ParamReportVO(String countInfo) {
        this.countInfo = countInfo;
    }

    public ParamReportVO(Double totalCount) {
        this.totalCount = totalCount;
    }


}
