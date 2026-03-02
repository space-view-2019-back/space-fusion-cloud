package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.entity.RAlgorithmSatellite;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.SAlgorithm;

import java.util.List;

/**
 * <p>
 * 算法关联卫星 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
public interface RAlgorithmSatelliteMapper extends BaseMapper<RAlgorithmSatellite> {
    List<SAlgorithm> findAlgorithmList(FindAlgorithmListDTO dto);
}
