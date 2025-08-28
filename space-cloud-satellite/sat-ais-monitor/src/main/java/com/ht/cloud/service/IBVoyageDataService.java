package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.ship.QueryShipAreaDto;
import com.ht.cloud.model.entity.BVoyageData;
import com.ht.cloud.model.vo.ship.ShipInfoVo;
import com.ht.cloud.model.vo.ship.ShipPointVo;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */

public interface IBVoyageDataService extends IService<BVoyageData> {

    List<ShipInfoVo> queryShip(String item);

    List<ShipPointVo> queryArea(QueryShipAreaDto areaShipDto);

}
