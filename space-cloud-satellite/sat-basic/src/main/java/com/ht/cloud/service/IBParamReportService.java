package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.exception.ParamDataNullException;
import com.ht.cloud.model.bo.param.ReportQueryBO;
import com.ht.cloud.model.bo.param.ReportTotalDetailBO;
import com.ht.cloud.model.entity.BParamReport;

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

    List<BParamReport> getParamReportList(Long reportId, Long userId);

    List<BParamReport> getParamReportList(Long reportId, Long satelliteId, Long userId);

    List<List<ReportTotalDetailBO>> calcReport(ReportQueryBO queryBO) throws ParamDataNullException;
}
