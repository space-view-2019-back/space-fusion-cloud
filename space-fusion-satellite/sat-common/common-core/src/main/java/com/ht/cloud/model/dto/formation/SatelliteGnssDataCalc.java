package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.LocalDateTimeUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;


@Data
@NoArgsConstructor
public class SatelliteGnssDataCalc {

    /**
     * Key: 卫星ID
     * value: 最后一条GNSS数据
     */
    public Map<Long,SatelliteGnssData> gnssDataMap;

}
