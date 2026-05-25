package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wang
 * @since 2023-03-22
 */
public interface IBParamReportService extends IService<BParamReport> {

    String getQueueCondition(Long reportQueueId);


    void updateQueueStatus(Long reportQueueId, ReportQueueStatusEnum reportQueueStatusEnum);

    void updateQueueProgress(Long reportQueueId, BigDecimal reportProgress);

    List<BParamReport> loadHandleParamReport();
}
