package com.ht.cloud.model.dto.emposat;

import lombok.Data;

/**
 * 外部推送轨道瞬根请求体
 * 接口路径: PUT /orbit/orbit/kepler
 */
@Data
public class OrbitKeplerDTO {

    /**
     * 卫星id（必选），见卫星代号
     */
    private String sateId;

    /**
     * 瞬根历元时间（必选），UTC时间
     */
    private String epoch;

    /**
     * 半长轴（必选）
     */
    private String a;

    /**
     * 偏心率（必选）
     */
    private String e;

    /**
     * 倾角（必选）
     */
    private String i;

    /**
     * 升交点赤经（必选）
     */
    private String raan;

    /**
     * 近地点幅角（必选）
     */
    private String pa;

    /**
     * 平近点角（必选）
     */
    private String ma;

    /**
     * 大气阻尼系数（可选）
     */
    private String cd;

    /**
     * 太阳光压系数（可选）
     */
    private String cr;
}
