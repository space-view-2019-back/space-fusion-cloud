package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSatelliteExtMapper;
import com.ht.cloud.model.entity.BSatelliteExt;
import com.ht.cloud.service.IBSatelliteExtService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 卫星扩展表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-07-17
 */
@Service
public class BSatelliteExtServiceImpl extends ServiceImpl<BSatelliteExtMapper, BSatelliteExt> implements IBSatelliteExtService {

    @Override
    public List<BSatelliteExt> listBySatelliteIdsAndType(List<Long> satelliteIds, String type) {
        if (CollectionUtil.isEmpty(satelliteIds) || type == null || type.isBlank()) {
            return Collections.emptyList();
        }
        return baseMapper.selectBySatelliteIdsAndType(satelliteIds, type);
    }
}
