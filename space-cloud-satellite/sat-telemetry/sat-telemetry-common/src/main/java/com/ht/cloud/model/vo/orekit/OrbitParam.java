package com.ht.cloud.model.vo.orekit;

import lombok.Data;

/**
 * @program: sat-manager-cloud
 * @description: DataType.h中ORBIT_PARAM_STRUCT
 * @author: JiachengLai
 * @create: 2022-04-20
 **/

@Data
public class OrbitParam {
    private Double dA0;
    private Float da;
    private Float i0;
    private Float RAAN0;
    private Float dRAAN;
    private Float Epsi0;
    private Float dEpsi;
    private Float Yita0;
    private Float dYita;
    private Float dOmega;
    private Float Lamda0;
    private Double Lamda1;
    private Float Lamda2;
    private Double T0;// 轨道参数相对星载机0时的时差 s
}
