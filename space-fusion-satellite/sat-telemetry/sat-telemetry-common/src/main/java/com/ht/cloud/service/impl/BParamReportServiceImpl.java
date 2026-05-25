package com.ht.cloud.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BParamReportMapper;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;
import com.ht.cloud.service.IBParamReportService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wang
 * @since 2023-03-22
 */
@Slf4j
@Service
@DS("pgMaster")
public class BParamReportServiceImpl extends ServiceImpl<BParamReportMapper, BParamReport> implements IBParamReportService {

    @Autowired
    private BParamReportMapper paramReportMapper;


    @Override
    public String getQueueCondition(Long reportQueueId) {
        return paramReportMapper.getQueueCondition(reportQueueId);
    }

    @Override
    public void updateQueueStatus(Long reportQueueId, ReportQueueStatusEnum reportQueueStatusEnum) {
        paramReportMapper.updateQueueStatus(reportQueueId,reportQueueStatusEnum.getType());
    }

    @Override
    public void updateQueueProgress(Long reportQueueId, BigDecimal reportProgress) {
        paramReportMapper.updateQueueProgress(reportQueueId,reportProgress);
    }

    @Override
    public List<BParamReport> loadHandleParamReport() {
       return lambdaQuery().in(BParamReport::getStatus, List.of(ReportQueueStatusEnum.QUEUING,ReportQueueStatusEnum.GENERATING)).list();
    }


}
