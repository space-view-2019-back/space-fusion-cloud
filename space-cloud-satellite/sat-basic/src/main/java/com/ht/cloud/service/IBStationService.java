package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.vo.StationDetailInfoVO;
import com.ht.cloud.model.vo.StationVO;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-03-26
 */
public interface IBStationService extends IService<BStation> {

    List<StationDetailInfoVO> getStationDetailInfo(Long stationId);

    BStation getStation(Long id);

    List<StationVO> list(Long satelliteId);

    BStation getStationByCache(String bitMark);
}
