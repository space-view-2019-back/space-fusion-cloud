package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.report.QueryParamReportDTO;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.vo.report.ParamReportDetailVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wang
 * @since 2023-03-22
 */
public interface BParamReportMapper extends BaseMapper<BParamReport> {

    Page<ParamReportDetailVO> listPage(@Param("query") QueryParamReportDTO dto);

    List<BParamReport> getParamReportList(
            @Param("reportId") Long reportId,
            @Param("satelliteId") Long satelliteId,
            @Param("assignIdList") Set<Long> assignIdList);
}
