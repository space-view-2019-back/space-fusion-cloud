package com.ht.cloud.model.vo.report;

import com.ht.cloud.model.dto.report.ParamReportQueueDTO;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 参数报表详情VO
 *
 * @author Wh
 * @since 2026-05-25
 */
@Data
@NoArgsConstructor
public class ParamReportDataVO {

    /**
     * 条件数据
     */
    private ParamReportQueueDTO condition;

    private Map<String,String> dataMap;

    public ParamReportDataVO(ParamReportQueueDTO condition) {
        this.condition = condition;
    }
}