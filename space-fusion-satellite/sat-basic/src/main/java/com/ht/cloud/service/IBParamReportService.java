package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.exception.ParamDataNullException;
import com.ht.cloud.model.bo.param.ReportTotalDetailBO;
import com.ht.cloud.model.dto.report.ParamReportQueueDTO;
import com.ht.cloud.model.dto.report.QueryParamReportDTO;
import com.ht.cloud.model.dto.report.ShareReportDTO;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.entity.BParamReportQueue;
import com.ht.cloud.model.vo.report.ParamReportDetailVO;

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

    Page<ParamReportDetailVO> listPage(QueryParamReportDTO dto);

    List<BParamReport> getParamReportList(Long reportId, Long userId);

    List<BParamReport> getParamReportList(Long reportId, Long satelliteId, Long userId);

    List<List<ReportTotalDetailBO>> calcReport(BParamReportQueue queue, ParamReportQueueDTO dto) throws ParamDataNullException;

    void shareReport(ShareReportDTO dto);
}
