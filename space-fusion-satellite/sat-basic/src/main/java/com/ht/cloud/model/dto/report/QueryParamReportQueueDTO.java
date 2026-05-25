package com.ht.cloud.model.dto.report;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BParamReportQueue;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class QueryParamReportQueueDTO extends  Page<BParamReportQueue> {

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 报表描述，用于说明本次报表生成任务的用途或备注
     */
    private String reportDesc;


    private Long userId;

}
