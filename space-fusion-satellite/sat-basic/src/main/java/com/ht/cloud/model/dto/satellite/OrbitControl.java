package com.ht.cloud.model.dto.satellite;

import com.sf.core.utils.StrUtil;
import lombok.Data;

/**
 * 轨道控制参数类，用于描述轨道控制参数。
 */
@Data
public class OrbitControl {

    /**
     * 推力
     */
    private double thrust = 0.00;

    /**
     * 推进连续工作时长
     */
    private int continuousOperationTime;

    /**
     * 可变轨能力
     */
    private double variableOrbitCapability = 0.00;

    /**
     * 每轨可提供
     */
    private double numberOfPropulsion = 0.00;

    /**
     * 剩余总冲
     */
    private double remainingImpulse = 0.00;

    /**
     * 备注
     */
    private String remark = StrUtil.EMPTY;

}
