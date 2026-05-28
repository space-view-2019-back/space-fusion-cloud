package com.ht.cloud.model.dto.report;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BParamReport;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class QueryParamReportDTO extends  Page<BParamReport> {

    /**
     * 卫星IDs
     */
    private List<Long> satelliteIds;

    /**
     * 报表名称
     */
    private String reportName;

    private Long loginId ;

}
