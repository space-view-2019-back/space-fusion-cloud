package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.unit.QuerySatelliteUnitBo;
import com.ht.cloud.model.bo.unitTotal.QuerySatelliteUnitGroup;
import com.ht.cloud.model.entity.BSatelliteUnit;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-12-13
 */
public interface IBSatelliteUnitService extends IService<BSatelliteUnit> {

    Page<BSatelliteUnit> listPage(QuerySatelliteUnitBo satelliteUnitBo);

    List<BSatelliteUnit> queryTotalGroup(List<QuerySatelliteUnitGroup> queryGroups);
}
