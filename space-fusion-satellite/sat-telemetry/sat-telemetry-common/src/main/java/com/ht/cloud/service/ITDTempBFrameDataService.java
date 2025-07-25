package com.ht.cloud.service;

import com.ht.cloud.model.entity.BFrameData;


public interface ITDTempBFrameDataService {

    /**
     * 查询遥测帧数据
     */
    BFrameData query(Long satelliteI);

}
