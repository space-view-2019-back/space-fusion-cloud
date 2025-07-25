package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.bo.SatelliteStationBO;
import com.ht.cloud.model.entity.RSatelliteStation;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-09-18
 */
public interface RSatelliteStationMapper extends BaseMapper<RSatelliteStation> {
    List<SatelliteStationBO> getInfoBySatId(Long satelliteId);

    @Select("SELECT DISTINCT\n" +
            "  station_id\n" +
            "FROM\n" +
            "\tr_satellite_station \n" +
            "WHERE\n" +
            "  r_satellite_station.satellite_id = #{satelliteId}")
    List<Long> getStationIds(Long satelliteId);
}
