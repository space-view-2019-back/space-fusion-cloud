package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSatelliteUnitMapper;
import com.ht.cloud.model.bo.unit.QuerySatelliteUnitBo;
import com.ht.cloud.model.bo.unitTotal.QuerySatelliteUnitGroup;
import com.ht.cloud.model.entity.BSatelliteUnit;
import com.ht.cloud.service.IBSatelliteUnitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-12-13
 */
@Service
public class BSatelliteUnitServiceImpl extends ServiceImpl<BSatelliteUnitMapper, BSatelliteUnit> implements IBSatelliteUnitService {

    @Autowired
    private BSatelliteUnitMapper satelliteUnitMapper;

    @Override
    public Page<BSatelliteUnit> listPage(QuerySatelliteUnitBo satelliteUnitBo) {
        Page<BSatelliteUnit> unitPage = satelliteUnitMapper.listPage(satelliteUnitBo);
        if (CollectionUtil.isNotEmpty(unitPage.getRecords())) {
            unitPage.getRecords().forEach(item -> item.init());
        }
        return unitPage;
    }

    @Override
    public List<BSatelliteUnit> queryTotalGroup(List<QuerySatelliteUnitGroup> queryGroups) {
        return satelliteUnitMapper.queryTotalGroup(queryGroups);
    }
}
