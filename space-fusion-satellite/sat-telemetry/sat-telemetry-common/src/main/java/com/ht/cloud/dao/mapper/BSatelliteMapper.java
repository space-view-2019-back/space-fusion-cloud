package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BSatellite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-22
 */
public interface BSatelliteMapper extends BaseMapper<BSatellite> {

    List<BSatellite> pushHySatelliteMap();

    List<BSatellite> pushEfSatelliteMap();
}
