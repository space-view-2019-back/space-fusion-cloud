package com.ht.cloud.service;

import com.ht.cloud.model.entity.BFrameData;

import java.util.List;


public interface ITDTempBFrameDataService {

    /**
     * 查询遥测帧数据
     */
    BFrameData query(Long satelliteI);

    List<BFrameData> queryByTime(Long satelliteId, Long startTime, Long endTime);
}
