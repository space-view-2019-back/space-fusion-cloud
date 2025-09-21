package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiIndicatorDTO;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 * 指标信息表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface BKpiIndicatorMapper extends BaseMapper<BKpiIndicator> {

    Page<BKpiIndicator> listPage(QueryKpiIndicatorDTO queryDto);

}
