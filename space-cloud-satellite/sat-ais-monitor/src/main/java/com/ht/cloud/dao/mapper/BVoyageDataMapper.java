package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.ship.QueryShipAreaDto;
import com.ht.cloud.model.entity.BVoyageData;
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
public interface BVoyageDataMapper extends BaseMapper<BVoyageData> {

    List<BVoyageData> queryShip(@Param("item") String item);

    List<ShipPointVo> queryArea(@Param("query") QueryShipAreaDto areaShipDto);
}
