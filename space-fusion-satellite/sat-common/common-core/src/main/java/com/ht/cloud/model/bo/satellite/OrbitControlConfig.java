package com.ht.cloud.model.bo.satellite;

import com.sf.core.utils.StrUtil;
import lombok.Data;

/**
 * 轨道控制参数类，用于描述轨道控制参数。
 */
@Data
public class OrbitControlConfig {

    /**
     * 推力
     */
    private double thrust = 0.00;

    /**
     * 比冲
     */
    private double specificImpulse = 0.00;

    /**
     * 单次点火最大时长
     */
    private Long maxIgnTime;

    /**
     * 单次点火最小时长
     */
    private Long minIgnTime;

    /**
     * 连续轨控最多圈数
     */
    private Integer maxTkOrbits;

    /**
     * 电推启动延时
     */
    private Long epStartDelay;

    /**
     * 地影区许用时长
     */
    private Long eclipseAllowTime;

    /**
     * 剩余总冲
     */
    private double remainingImpulse = 0.00;

    /**
     * 剩余质量
     */
    private double remainingQuality = 0.00;

    /**
     * 备注
     */
    private String remark = StrUtil.EMPTY;

}
