package com.ht.cloud.model.vo.orekit;

import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: DataType.h中GPS_DATA_STRUCT
 * @author: JiachengLai
 * @create: 2022-02-07
 **/

@Data
public class GPSData {
    /**
     * 星时相对于GPS0时的累计秒
     */
    private Double GPSTime;

    /**
     * GPS基准时间
     * QX-1 2017-01-01 00:00:00（UTC）
     */
    private Double GPSTime0;

    private Float[] R;

    private Float[] V;

    private Boolean bFlagValid;
}
