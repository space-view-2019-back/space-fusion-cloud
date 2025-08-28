package com.ht.cloud.model.bo;

import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: 轨道14根数对象，用于轨道上注数据块制作。
 * @author: JiachengLai
 * @create: 2024-07-22
 **/
@Data
public class OrbitElements14 {
    /**
     * t0时刻轨道拟平半长轴减去地球半径之后的值
     * 单位：米
     * 范围：600000～800000
     */
    private Double deltaA0;

    /**
     * 拟平半长轴的一阶长期系数(由大气阻力及地球引力引起)
     * 单位：米/秒
     * 范围：-10^-4~10^-4
     */
    private Double aDelta;

    /**
     * t0时刻拟平轨道倾角
     * 单位：弧度
     * 范围：0≤i0≤π
     */
    private Double i0;

    /**
     * t0时刻拟平升交点赤经
     * 单位：弧度
     * 范围：0~2π
     */
    private Double bigOmega0;

    /**
     * 拟平升交点赤经的一阶长期项系数(由J2、J4项摄动引起)
     * 单位：弧度/秒
     * 范围：-10^-6~10^-6（量级）
     */
    private Double bigOmega1;

    /**
     * ξ0=ecosω0
     */
    private Double xi0;

    /**
     * ξ的一阶长期项系数(由大气阻力引起)
     * 单位：无
     * 范围：-10^-12~10^-12（量级）
     */
    private Double xiDelta;

    /**
     * η0=-esinω0
     */
    private Double eta0;

    /**
     * η的一阶长期项系数(由大气阻力及地球引力摄动引起)
     * 单位：无
     * 范围：-10^-12~10^-12
     */
    private Double etaDelta;

    /**
     * 拟平近地点幅角的一阶长期项系数(由J2项摄动引起)
     * 单位：弧度/秒
     * 范围：-10^-6~10^-6（量级）
     */
    private Double smallOmega1;

    /**
     * 时刻的初值，为时刻拟平平近地点角
     * 单位：弧度
     * 范围：0~2π
     */
    private Double lambda0;

    /**
     * λ的长期项系数(由J2、J4项摄动引起)
     * 单位：弧度/秒
     * 范围：10^-6量级
     */
    private Double lambda1;

    /**
     * λ的二阶长期系数(由大气阻力引起)
     * 单位：弧度/秒^2
     * 范围：-10^-10~10^-10
     */
    private Double lambda2;

    /**
     * 注入的轨道参数的参考时刻
     * 单位：秒
     */
    private Double t0;
}
