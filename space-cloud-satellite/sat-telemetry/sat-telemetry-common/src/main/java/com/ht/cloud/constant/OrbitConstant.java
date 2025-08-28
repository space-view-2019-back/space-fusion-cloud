package com.ht.cloud.constant;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-04-20
 **/

public class OrbitConstant {
    public static final double g_dStarTime = 0.0;


    public static final double J2 = .1082629989051944e-2;
    public static final double J4 = -.16109876099999999e-5;

    public static final float EPS = 1.0e-7f;

    /*地球赤道平均半径(WGS84)(m)*/
    public static final double AE = 6378137.0;

    /*地球自转角速度(rad/s)*/
    public static final float WE = 0.7292115e-4f;

    /*地球引力常数(WGS84)(m^3/s^2)*/
    public static final float UE = 3.986004418e+14f;
    /*J2000系定义儒略日*/
    public static final double JDJ2000 = 2451545.0;
}
