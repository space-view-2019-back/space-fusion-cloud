package com.ht.cloud.model.vo.orekitCalc;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * GNSS 轨道递推误差结果VO
 * <p>
 * 返回将前一时刻GNSS递推至当前时刻后，
 * 递推轨道姿态四元数与实测轨道姿态四元数之间的误差欧拉角（123转序，单位：°）。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GnssOrbitPropagateVO {

    /**
     * 误差欧拉角X分量（绕X轴，单位：°）
     */
    private Double eulerX;

    /**
     * 误差欧拉角Y分量（绕Y轴，单位：°）
     */
    private Double eulerY;

    /**
     * 误差欧拉角Z分量（绕Z轴，单位：°）
     */
    private Double eulerZ;
}
