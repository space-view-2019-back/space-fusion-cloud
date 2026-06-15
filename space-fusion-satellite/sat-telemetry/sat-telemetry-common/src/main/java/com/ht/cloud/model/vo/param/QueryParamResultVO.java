package com.ht.cloud.model.vo.param;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.Map;

@Data
@NoArgsConstructor
public class QueryParamResultVO {

    /**
     * 星上时间
     */
    private Timestamp satelliteTime;

    /**
     * 数据Map
     */
    private Map<Long,Double> dataMap;

}
