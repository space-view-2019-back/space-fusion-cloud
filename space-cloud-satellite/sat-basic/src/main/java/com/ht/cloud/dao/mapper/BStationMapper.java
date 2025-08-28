package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.vo.StationDetailInfoVO;
import com.ht.cloud.model.vo.StationVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2021-03-26
 */
public interface BStationMapper extends BaseMapper<BStation> {

    @Select("select bs.id, bs.name, rs.function  from b_station bs inner join r_station_detail rs "
            + " on bs.id = rs.station_id where bs.id = #{stationId} and bs.status = true")
    List<StationDetailInfoVO> getStationDetailInfo(Long stationId);

    List<StationVO> list(@Param("satelliteId") Long satelliteId);
}
