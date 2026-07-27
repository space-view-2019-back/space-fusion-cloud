package com.ht.cloud.model.vo.orekitCalc;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * J2000 坐标系太阳方向单位矢量结果VO
 * <p>
 * 返回从地球指向太阳在 EME2000（J2000）坐标系下的归一化方向矢量分量，
 * 供太敏数据交叉诊断算法（步骤2）计算 Si 使用。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SunVectorJ2000VO {

    /**
     * 太阳方向单位矢量 X 分量（J2000坐标系）
     */
    private Double x;

    /**
     * 太阳方向单位矢量 Y 分量（J2000坐标系）
     */
    private Double y;

    /**
     * 太阳方向单位矢量 Z 分量（J2000坐标系）
     */
    private Double z;
}
