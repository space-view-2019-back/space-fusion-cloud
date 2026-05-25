package com.ht.cloud.model.dto.emposat;

import lombok.Data;

/**
 * 外部推送轨道TLE请求体
 * 接口路径: PUT /orbit/orbit/tle
 */
@Data
public class OrbitTleDTO {

    /**
     * 卫星id（必选），见卫星代号
     */
    private String sateId;

    /**
     * TLE数据行1（必选）
     */
    private String tle1;

    /**
     * TLE数据行2（必选）
     */
    private String tle2;
}
