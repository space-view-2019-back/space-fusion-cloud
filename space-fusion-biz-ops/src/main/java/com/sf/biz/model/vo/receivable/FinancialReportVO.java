package com.sf.biz.model.vo.receivable;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinancialReportVO {


    /**
     * 报表名称
     */
    private String reportTitle;

    /**
     * 数据列表
     */
    private List<List<String>> dataList = new ArrayList<>();

    public FinancialReportVO(String reportTitle) {
        this.reportTitle = reportTitle;
    }
}

