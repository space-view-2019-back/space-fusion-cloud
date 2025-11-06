package com.sf.biz.model.vo.receivable;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.util.CalcUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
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

