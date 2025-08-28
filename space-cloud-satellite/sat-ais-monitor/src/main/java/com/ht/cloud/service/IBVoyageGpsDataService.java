package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryDayTotalDto;
import com.ht.cloud.model.dto.ship.QueryAisTrack;
import com.ht.cloud.model.entity.BVoyageGpsData;
import com.ht.cloud.model.vo.ship.AisTrackVo;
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

public interface IBVoyageGpsDataService extends IService<BVoyageGpsData> {

    List<AisTrackVo> searchTrack(QueryAisTrack query);

    List<ShipPointVo> dayTotal(QueryDayTotalDto queryDto);
}
