package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BVoyagePointData;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@DS("ais-db")
public interface BVoyagePointDataMapper extends BaseMapper<BVoyagePointData> {

}
