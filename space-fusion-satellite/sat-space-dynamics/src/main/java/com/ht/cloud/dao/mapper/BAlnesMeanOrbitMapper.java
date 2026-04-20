package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * <p>
 * 卫星轨道参数表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-03-31
 */
public interface BAlnesMeanOrbitMapper extends BaseMapper<BAlnesMeanOrbit> {

    List<BAlnesMeanOrbit> getLastData(List<Long> basicSatelliteIds);
}
