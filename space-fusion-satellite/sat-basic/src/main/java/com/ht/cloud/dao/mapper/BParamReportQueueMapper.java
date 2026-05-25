package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.report.QueryParamReportQueueDTO;
import com.ht.cloud.model.entity.BParamReportQueue;
import com.ht.cloud.model.vo.report.ParamReportQueueVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 报表规划队列表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-05-20
 */
public interface BParamReportQueueMapper extends BaseMapper<BParamReportQueue> {

    Page<ParamReportQueueVO> listPage(@Param("query") QueryParamReportQueueDTO dto);

}
