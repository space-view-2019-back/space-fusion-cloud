package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.bo.unit.QuerySatelliteUnitBo;
import com.ht.cloud.model.bo.unitTotal.QuerySatelliteUnitGroup;
import com.ht.cloud.model.entity.BSatelliteUnit;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-12-13
 */
public interface BSatelliteUnitMapper extends BaseMapper<BSatelliteUnit> {

    Page<BSatelliteUnit> listPage(QuerySatelliteUnitBo satelliteUnitBo);

    List<BSatelliteUnit> queryTotalGroup(@Param("queryList") List<QuerySatelliteUnitGroup> queryGroups);
}
