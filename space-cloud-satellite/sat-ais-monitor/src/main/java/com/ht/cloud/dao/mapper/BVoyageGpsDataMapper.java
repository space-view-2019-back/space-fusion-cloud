package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.QueryDayTotalDto;
import com.ht.cloud.model.dto.ship.QueryAisTrack;
import com.ht.cloud.model.entity.BVoyageGpsData;
import com.ht.cloud.model.vo.ship.AisTrackVo;
import com.ht.cloud.model.vo.ship.ShipPointVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@DS("ais-db")
public interface BVoyageGpsDataMapper extends BaseMapper<BVoyageGpsData> {

    List<AisTrackVo> searchTrack(@Param("query") QueryAisTrack query);

    List<ShipPointVo> dayTotal(@Param("query") QueryDayTotalDto queryDto);
}
