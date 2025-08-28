package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BParamReport;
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

    List<BParamReport> getParamReportList(
            @Param("reportId") Long reportId,
            @Param("satelliteId") Long satelliteId,
            @Param("assignIdList") Set<Long> assignIdList);
}
