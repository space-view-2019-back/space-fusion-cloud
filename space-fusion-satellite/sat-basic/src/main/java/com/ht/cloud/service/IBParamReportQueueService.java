package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.report.ParamReportQueueDTO;
import com.ht.cloud.model.dto.report.QueryParamReportQueueDTO;
import com.ht.cloud.model.entity.BParamReportQueue;
import com.ht.cloud.model.vo.report.ParamReportQueueVO;

/**
 * <p>
 * 报表规划队列表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-05-20
 */
public interface IBParamReportQueueService extends IService<BParamReportQueue> {

    Page<ParamReportQueueVO> listPage(QueryParamReportQueueDTO dto);

    Long countHandleReport(Long userId);

    String addReportQueue(ParamReportQueueDTO dto, Long userId);

}
