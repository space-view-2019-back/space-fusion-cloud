package com.ht.cloud.utils;

import com.ht.cloud.constant.OrbitConstant;
import com.ht.cloud.model.vo.orekit.GPSData;
import com.ht.cloud.model.vo.orekit.OrbitElement;
import com.ht.cloud.model.vo.orekit.OrbitParam;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-02-07
 **/

public class OrbitUtil {

    /**
     * GPS数据转换（Orbit.c中GPSConversion函数）
     *
     * @param pGPSData GPS数据
     * @param FDHGPS   GPS数据是否有效
     * @param QEI      J2000到ECF旋转四元数
     * @param Ri       J2000下位置(m)
     * @param Vi       J2000下速度(m/s)
     * @return OEGPS GPS数据所求轨道根数(7维, a,e,i,OMG,w,f,JdUTC) JdUTC:当前UTC儒略日
     */
    public static void GPSConversion(GPSData pGPSData, Boolean FDHGPS, Float[] QEI, Float[] Ri, Float[] Vi,
                                     OrbitElement OE_Pre, OrbitElement OE_GPS, OrbitParam OrbPram_GPS) {
        /* 数据定义 */
        Float[] RI = new Float[3], VI = new Float[3], VEi = new Float[3];
        Float WEe[] = {0.0f, 0.0f, OrbitConstant.WE}, WEi[] = new Float[3];
        Float VTemp[] = new Float[3];
        double dDt = 0.0;
        OrbitParam OrbitParamUpdata;
        float a, b;
        boolean bFlag = true;

        double UTCGPS = pGPSData.getGPSTime();

        /* 惯性系位置速度求解 */
        OrbitMathUtil.Normalize(QEI);

        /* 惯性位置*/
        RI = OrbitMathUtil.QConjV3Prod(QEI, pGPSData.getR());

        /*地球自转角速度在惯性系下投影*/
        WEi = OrbitMathUtil.QConjV3Prod(QEI, WEe);
        /*地固速度投影到惯性系下*/
        VEi = OrbitMathUtil.QConjV3Prod(QEI, pGPSData.getV());
        /*Cross(Wei,R)*/
        VTemp = OrbitMathUtil.VecCross(WEi, RI);
        /*惯性速度: Vi=Ve+Cross(Wei,R)*/
        VI = OrbitMathUtil.VecSum(VEi, VTemp);

        OrbitMathUtil.Cpy(RI, Ri);
        OrbitMathUtil.Cpy(VI, Vi);

        // 位置速度求解瞬时轨道根数
        Integer IsPa = 0;
        Cartesian2Classical(RI, VI, OE_GPS, IsPa);
        // 瞬时轨道根数转平根数
        OrbitElement OECal = OE_GPS;
        Classical2Mean14(OECal, OrbPram_GPS, UTCGPS);
        OrbitParamUpdata = OrbPram_GPS;
        dDt = OrbitConstant.g_dStarTime - UTCGPS;

        // 判断GPS数据是否有效
        if (FDHGPS) {
            a = (OrbitMathUtil.Normal(pGPSData.getR()) - 6928000.0f);
            b = (OrbitMathUtil.Normal(pGPSData.getV()) - 7500.0f);
            if (Math.abs(a) > 100000.0f || Math.abs(b) > 100) {
                bFlag = false;

            }
        }
        pGPSData.setBFlagValid(bFlag);
    }

    /**
     * 协议天球坐标系(CIS,J2000)到协议地球坐标系(CTS,ECF)的坐标旋转四元数
     *
     * @param dJdTDB TDB儒略日(天)
     * @param dGMST  格林尼治平恒星时(h)
     * @return qQEI  J2000到ECF的旋转四元数
     */
    public static Float[] J20002ECF(Double dJdTDB, Double dGMST, Float[] qQEI) {
        Float[][] adER = MatER(dGMST);
        Float[][] adCI = MatCI(dJdTDB);
        Float[][] adEI = new Float[3][3];
        OrbitMathUtil.MtxPrdMtx(adER, adCI, adEI, 3, 3, 3);
        OrbitMathUtil.C2Q(adEI, qQEI);
        return qQEI;
    }

    /**
     * 由笛卡尔参数(位置、速度)计算经典轨道参数
     *
     * @param Ri      三维数组，惯性位置(m)
     * @param Vi      惯性位置(m)
     * @param OE      返回值，6维向量, 卫星轨道根数, 依次为：
     *                a|h: 半长轴|单位质量角动量, 当返回Pa为0时为a, 否则为h, 单位为m或m2/s
     *                e: 偏心率, e≥0
     *                i: 轨道倾角, 0≤i＜π, 单位弧度
     *                OMG: 升交点赤经, 0≤OMG＜2π, 单位弧度
     *                w: 近地点幅角, 0≤w＜2π, 单位弧度
     *                f: 真近点角, 0≤f＜2π, 单位弧度;
     * @param pIsPara 返回值，用来确定是否为抛物线轨道,如果是则返回TRUEM,否则返回FALSEM;当Pa为FALSEM, vOE的"a|h"分量应返回a,否则为h.
     */
    public static Integer Cartesian2Classical(Float[] Ri, Float[] Vi, OrbitElement OE, Integer pIsPara) {
        float dHx, dHy, dHz;
        float dI, dOMG;
        float dEcc, dEx, dEy, dEz;
        float dW, dSini, dDown;
        float dU, dX, dY, dZ, dF;
        int Pa, i;
        double dAh, dH, dtemp;

        Float[] adH = OrbitMathUtil.VecCross(Ri, Vi);
        dH = Math.sqrt(adH[0] * adH[0] + adH[1] * adH[1] + adH[2] * adH[2]);

        /*adH 算i,OMG*/
        dHx = adH[0];
        dHy = adH[1];
        dHz = adH[2];
        if (Math.abs(dH) < OrbitConstant.EPS) {
            dI = 0.0f;
        } else {
            dI = (float) Math.acos(dHz / dH);
        }
        dOMG = OrbitMathUtil.Atan2h(dHx, -dHy);/*20111108*/

        /*V,H,R算E,e*/
        /*E=cross(V,H)/uE-normal(R);*/

        /* 获取adVTemp1 */
        Float[] adVTemp1 = OrbitMathUtil.VecMulNum(OrbitMathUtil.VecCross(Vi, adH), 3, 1.0f / OrbitConstant.UE);

        /* 获取adVTemp2 */
        Float[] adVTemp2 = new Float[3];
        for (i = 0; i < 3; i++) {
            adVTemp2[i] = Ri[i];
        }
        OrbitMathUtil.Normalize(adVTemp2);

        /* 获取dEcc */
        Float[] adE = new Float[3];
        for (i = 0; i < 3; i++) {
            adE[i] = adVTemp1[i] - adVTemp2[i];
        }
        dEcc = OrbitMathUtil.Normal(adE);

        /*E,OMG,i算w*/
        dEx = adE[0];
        dEy = adE[1];
        dEz = adE[2];
        dSini = (float) Math.sin(dI);
        if (Math.abs(dSini) <= OrbitConstant.EPS) {
            dW = OrbitMathUtil.Atan2h(dEy, dEx);
        } else {
            dDown = (dEy * (float) Math.sin(dOMG) + dEx * (float) Math.cos(dOMG)) * dSini;
            dW = OrbitMathUtil.Atan2h(dEz, dDown);
        }
        /*i,OMG,R,w算f*/
        dX = Ri[0];
        dY = Ri[1];
        dZ = Ri[2];
        if (Math.abs(dSini) <= OrbitConstant.EPS) {
            dU = OrbitMathUtil.Atan2h(dY, dX);
        } else {
            dDown = (dY * (float) Math.sin(dOMG) + dX * (float) Math.cos(dOMG)) * dSini;
            dU = OrbitMathUtil.Atan2h(dZ, dDown);
        }
        dF = dU - dW;
        dF = (float) (((dF < 0.0) ? 1.0f : 0.0f) * Math.PI * 2 + dF);

        /*e,h算ah*/
        if (Math.abs(dEcc - 1.0) < OrbitConstant.EPS) {
            Pa = 1;
            dAh = dH;
        } else {
            Pa = 0;
            dAh = Math.abs(1.0 - dEcc * dEcc) < OrbitConstant.EPS ? 0.0f : dH * dH / (OrbitConstant.UE * (1.0f - dEcc * dEcc));
        }

        /*输出*/
        OE.setDA(dAh);
        OE.setFe(dEcc);
        OE.setFI(dI);
        OE.setFRAAN(dOMG);
        OE.setFOmg(dW);
        OE.setFF(dF);
        OE.setFM(OMf(dF, dEcc));
        OE.setFLamda(OE.getFM() + OE.getFOmg());
        dtemp = OrbitMathUtil.X2Y(OE.getFLamda(), 0.0, Math.PI * 2);
        OE.setFLamda((float) dtemp);

        pIsPara = Pa;
        return pIsPara;
    }

    /**
     * 由经典轨道参数计算14个平均轨道参数
     *
     * @param OE    6维向量, 卫星轨道根数, 依次为:
     *              a: 半长轴(m)
     *              e: 偏心率(e≥0)
     *              i: 轨道倾角([0,π),rad)
     *              Ω: 升交点赤经([0,2π),rad)
     *              ω: 近地点幅角([0,2π),rad)
     *              f: 真近点角([0,2π),rad)
     * @param JdUTC 轨道参数对应UTC儒略日(天)
     * @param OEM14 返回值，14维向量, 14个平均轨道根数,  依次为:
     *              dA0: t0时刻半长轴相对量(m)
     *              Ad: 平半长轴a长期摄动系数
     *              i0: t0时刻轨道倾角(rad)
     *              OMG0: t0时刻升交点赤经([0,2π),rad)
     *              OMG1: 升交点赤经长期项摄动系数
     *              KESI0: t0时刻Kesi值
     *              KESId: Kesi的一次长期摄动系数
     *              ETA0: t0时刻Eta值
     *              ETAd: Eta的一次长期摄动系数
     *              w1: w的一阶摄动项系数
     *              LMD0: t0时刻的Lamda([0,2π),rad)
     *              LMD2: Lamda二次长期摄动系数
     *              n1: Lamda一次长期摄动系数
     *              JdUTC: 轨道参数对应星时(UTC约儒略日,天)
     */
    public static void Classical2Mean14(OrbitElement OE, OrbitParam OEM14, double JdUTC) {
        double dA_p, dA_s, dAn, dFabsA;
        double dKESI_p, dKESI_s, dKESIn, dFabsKESI;
        double dETA_p, dETA_s, dETAn, dFabsETA;
        double dSI_p, dSI_s, dSIn, dFabsSI;
        double dDW_p, dDW_s, dDWn, dFabsDW;
        double dLMD_p, dLMD_s, dLMDn, dFabsLMD;
        double dS_i, dSs_i, dS_2n;
        double dC_i, dC_2n;
        double dP_p, dA2p, dN;
        double dA, dE, dSI, dDW, dSW, dLMD, dTmp;
        final double cdA2 = 1.5 * OrbitConstant.J2;
        final double cdA4 = -35.0 / 8.0 * OrbitConstant.J4;
        final double cdEa = 1.0e-1;
        final double cdEk = 1.0e-7;
        final double cdEt = 1.0e-7;
        final double cdEi = 1.0e-4;
        final double cdEw = 1.0e-4;
        final double cdEl = 1.0e-4;
        int nCounter;

        dA = OE.getDA(); // a (m)
        dE = OE.getFe(); // e
        dSI = OE.getFI(); // i (rad)
        dDW = OE.getFRAAN(); // RAAN (rad)
        dSW = OE.getFOmg(); // w (rad)
        dLMD = OE.getFLamda(); // LMD=w+M

        dA_p = dA;
        dKESI_p = dE * Math.cos(dSW);
        dETA_p = -dE * Math.sin(dSW);
        dSI_p = dSI;
        dDW_p = dDW;
        dLMD_p = dLMD;
        nCounter = 0;

        do {
            /* 短周期项计算 */
            dP_p = dA_p * (1.0 - dKESI_p * dKESI_p - dETA_p * dETA_p);
            dA2p = Math.abs(dP_p) < OrbitConstant.EPS ? 0.0 : cdA2 * (OrbitConstant.AE) * (OrbitConstant.AE) / (dP_p * dP_p);
            dS_i = Math.sin(dSI);
            dC_i = Math.cos(dSI);
            dSs_i = dS_i * dS_i;
            dS_2n = Math.sin(2.0 * dLMD_p);
            dC_2n = Math.cos(2.0 * dLMD_p);
            dA_s = Math.abs(dA_p) < OrbitConstant.EPS ? 0.0 : cdA2 * (OrbitConstant.AE) * (OrbitConstant.AE) * dSs_i * dC_2n / dA_p;
            dSI_s = dA2p * dS_i * dC_i * dC_2n / 2.0;
            dDW_s = dA2p * dC_i * dS_2n / 2.0;
            dKESI_s = dA2p * ((1.0 - 1.25 * dSs_i) * Math.cos(dLMD_p) + 7.0 / 12.0 * dSs_i * Math.cos(3.0 * dLMD_p));
            dETA_s = dA2p * ((1.75 * dSs_i - 1.0) * Math.sin(dLMD_p) - 7.0 / 12.0 * dSs_i * Math.sin(3.0 * dLMD_p));
            dLMD_s = dA2p * (1.25 * dSs_i - 0.5) * dS_2n;
            /* 平根数更新 */
            dAn = dA - dA_s;
            dKESIn = dE * Math.cos(dSW) - dKESI_s;
            dETAn = -dE * Math.sin(dSW) - dETA_s;
            dSIn = dSI - dSI_s;
            dDWn = dDW - dDW_s;
            dLMDn = dLMD - dLMD_s;
            nCounter = nCounter + 1;/*不用 += */

            dFabsA = Math.abs(dAn - dA_p);
            dFabsKESI = Math.abs(dKESIn - dKESI_p);
            dFabsETA = Math.abs(dETAn - dETA_p);
            dFabsSI = Math.abs(dSIn - dSI_p);
            dFabsDW = Math.abs(dDWn - dDW_p);
            dFabsLMD = Math.abs(dLMDn - dLMD_p);
            /*20110712,shm,误差计算放在更新平根数之前*/
            dA_p = dAn;
            dKESI_p = dKESIn;
            dETA_p = dETAn;
            dSI_p = dSIn;
            dDW_p = dDWn;
            dLMD_p = dLMDn;
        } while ((nCounter < 5) && !((dFabsA < cdEa) && (dFabsKESI < cdEk) && (dFabsETA < cdEt)
                && (dFabsSI < cdEi) && (dFabsDW < cdEw) && (dFabsLMD < cdEl)));

        dP_p = dA_p * (1.0 - dKESI_p * dKESI_p - dETA_p * dETA_p);
        dA2p = Math.abs(dP_p) < OrbitConstant.EPS ? 0.0 : cdA2 * (OrbitConstant.AE) * (OrbitConstant.AE) / (dP_p * dP_p);
        dN = (Math.abs(dA_p) < OrbitConstant.EPS || dA_p < 0.0) ? 0.0 : Math.sqrt(OrbitConstant.UE / dA_p / dA_p / dA_p);
        dS_i = Math.sin(dSI_p);
        dSs_i = dS_i * dS_i;

        OEM14.setDA0(dA_p - (OrbitConstant.AE));/* dA0: t0时刻半长轴相对量(m)*/
        OEM14.setDa(0.0f);/* Ad: 平半长轴a长期摄动系数 */
        OEM14.setI0((float) dSI_p);/* i0: t0时刻轨道倾角(rad)*/
        OEM14.setRAAN0((float) dDW_p);/* OMG0: t0时刻升交点赤经 */
        OEM14.setDRAAN((float) (-dA2p * dN * Math.cos(dSI_p)));/* OMG1: 升交点赤经长期项摄动系数 */
        OEM14.setEpsi0((float) dKESI_p);/* KESI0: t0时刻Kesi值 */   /*e*/
        OEM14.setDEpsi(0.0f);/* KESId: Kesi的一次长期摄动系数*/
        OEM14.setYita0((float) dETA_p);/* ETA0: t0时刻Eta值*/    /*e*/
        OEM14.setDYita(0.0f);/* ETAd: Eta的一次长期摄动系数*/
        OEM14.setDOmega((float) (dA2p * dN * (2.0 - 2.5 * dSs_i)));/* w1: w的一阶摄动项系数*/
        OEM14.setLamda0((float) (OrbitMathUtil.X2Y(dLMD_p, 0.0, Math.PI * 2)).doubleValue());/* LMD0: t0时刻的Lamda*/

        dTmp = cdA4 / cdA2 * (12.0 / 7.0 + (21.0 / 4.0 - 93.0 / 14.0) * dSs_i);
        dTmp = (9.0 + (342.0 / 24.0 - 263.0 / 12.0) * dSs_i + dTmp);
        dTmp = (dA2p * dA2p * dN * dTmp);/*LMD2: Lamda二次长期摄动系数*/
        OEM14.setLamda2((float) dTmp);
        if (Math.abs(dA_p) < OrbitConstant.EPS) {
            OEM14.setLamda1(0.0);
        } else if (dP_p / dA_p < 0.0) {
            OEM14.setLamda1(0.0);
        } else {
            /* n1: Lamda一次长期摄动系数 */
            OEM14.setLamda1(dA2p * dN * (2.0 - 2.5 * dSs_i + (1.0 - 1.5 * dSs_i) * Math.sqrt(dP_p / dA_p)));
        }

        /* JdUTC */
        OEM14.setT0(JdUTC);
    }

    public static void OrbFrame(OrbitElement OE, Float[] Qei, Float[] Ri, Float[] Vi, Float[] h, Float[] Qoi, Float[] Woi) {
        float dR, dU, dOmega, dI;
        Float[][] Coi = new Float[3][3];
        dU = OE.getFF() + OE.getFOmg();
        dOmega = OE.getFRAAN();
        dI = OE.getFI();

        OrbitUtil.Classical2Cartesian(OE, Ri, Vi);
        dR = OrbitMathUtil.Normal(Ri);
        Coi[0][0] = (float) (-Math.sin(dU) * Math.cos(dOmega) - Math.cos(dU) * Math.cos(dI) * Math.sin(dOmega));
        Coi[0][1] = (float) (-Math.sin(dU) * Math.sin(dOmega) + Math.cos(dU) * Math.cos(dI) * Math.cos(dOmega));
        Coi[0][2] = (float) (Math.cos(dU) * Math.sin(dI));
        Coi[1][0] = (float) (-Math.sin(dI) * Math.sin(dOmega));
        Coi[1][1] = (float) (Math.sin(dI) * Math.cos(dOmega));
        Coi[1][2] = (float) (-Math.cos(dI));
        Coi[2][0] = (float) (-Math.cos(dU) * Math.cos(dOmega) + Math.sin(dU) * Math.cos(dI) * Math.sin(dOmega));
        Coi[2][1] = (float) (-Math.cos(dU) * Math.sin(dOmega) - Math.sin(dU) * Math.cos(dI) * Math.cos(dOmega));
        Coi[2][2] = (float) (-Math.sin(dU) * Math.sin(dI));
        OrbitMathUtil.C2Q(Coi, Qoi);
        Float[] RV = OrbitMathUtil.VecCross(Ri, Vi);
        Woi = OrbitMathUtil.VecMulNum(RV, 3, 1.0f / (dR * dR));
        OrbitMathUtil.Normalize(RV);
        OrbitMathUtil.Cpy(RV, h);

    }

    public static void Classical2Cartesian(OrbitElement OE, Float[] Ri, Float[] Vi) {
        Float[] adP = new Float[3], adQ = new Float[3];
        float dOmega, dW, dI, dAh, dEcc, dF, dP, dPr, dR;
        Float a;

        dW = OE.getFOmg();
        dOmega = OE.getFRAAN();
        dI = OE.getFI();
        dAh = (float) OE.getDA().doubleValue();
        dEcc = OE.getFe();
        dF = OE.getFF();

        adP[0] = (float) (Math.cos(dW) * Math.cos(dOmega) - Math.sin(dW) * Math.sin(dOmega) * Math.cos(dI));
        adP[1] = (float) (Math.sin(dOmega) * Math.cos(dW) + Math.sin(dW) * Math.cos(dOmega) * Math.cos(dI));
        adP[2] = (float) (Math.sin(dW) * Math.sin(dI));
        adQ[0] = (float) (-Math.sin(dW) * Math.cos(dOmega) - Math.cos(dW) * Math.sin(dOmega) * Math.cos(dI));
        adQ[1] = (float) (-Math.sin(dOmega) * Math.sin(dW) + Math.cos(dOmega) * Math.cos(dW) * Math.cos(dI));
        adQ[2] = (float) (Math.cos(dW) * Math.sin(dI));

        dP = dAh * (1 - dEcc * dEcc);
        dPr = ((float) Math.cos(dF)) * dEcc + 1.0f;
        dR = dP / dPr;
        /*V=(-P*sin(f)+Q*(e+cos(f)))*sqrt(p*uE)/p;*/
        a = (float) (-Math.sin(dF));
        Float[] Temp1 = OrbitMathUtil.VecMulNum(adP, 3, a);
        a = dEcc + (float) Math.cos(dF);
        Float[] Temp2 = OrbitMathUtil.VecMulNum(adQ, 3, a);
        Float[] Temp3 = OrbitMathUtil.VecSum(Temp1, Temp2);
        a = (float) Math.sqrt(dP * OrbitConstant.UE) / dP;
        Vi = OrbitMathUtil.VecMulNum(Temp3, 3, a);

        /*R=(P*cos(f)+Q*sin(f))*r;*/
        Temp1 = OrbitMathUtil.VecMulNum(adP, 3, (float) Math.cos(dF));
        Temp2 = OrbitMathUtil.VecMulNum(adQ, 3, (float) Math.sin(dF));
        Temp3 = OrbitMathUtil.VecSum(Temp1, Temp2);
        Ri = OrbitMathUtil.VecMulNum(Temp3, 3, dR);
    }

    /**
     * 地球旋转矩阵,即瞬时天球坐标系(CT)到瞬时地球坐标系(ET)的坐标旋转矩阵
     *
     * @param dGMST 格林尼治平恒星时(h)
     * @return er 地球旋转矩阵
     */
    public static Float[][] MatER(double dGMST) {
        return OrbitMathUtil.DCMz(OrbitMathUtil.H2RAD(dGMST));
    }

    /**
     * 由真近点角求椭圆轨道平近点角
     *
     * @param dF   真近点角,单位rad
     * @param dEcc 偏心率,0≤e＜1
     * @return 椭圆轨道平近点角, 0≤M＜2π,单位rad
     */
    public static Float OMf(float dF, float dEcc) {
        float dE, dM;

        if (dEcc < 0.0) {
            dEcc = 0.0f;
        } else if (dEcc >= 1.0) {
            dEcc = 1.0f - OrbitConstant.EPS;
        } else {
            // do nothing
        }
        if (Math.abs(1.0 - dEcc) < OrbitConstant.EPS || Math.abs(dF / 2.0 - Math.PI / 2.0) < OrbitConstant.EPS) {
            dE = 0.0f;
        } else {
            dE = (float) Math.atan(Math.tan(dF / 2.0) / Math.sqrt((1.0 + dEcc) / (1.0 - dEcc)));
        }
        if (dE < 0.0) {
            dE += Math.PI;
        }
        dE *= 2.0f;
        dM = dE - dEcc * ((float) Math.sin(dE));

        return dM;
    }

    /**
     * 计算格林尼治平恒星时(GMST,Greenwich Mean Sidereal Time)
     *
     * @param dJdUT1 UT1儒略日(天)
     * @param JC     儒略世纪数
     * @return 格林尼治平恒星时, GMST∈[0,24h)
     */
    public static Double GMST(Double dJdUT1, Double JC) {
        /* Greenwich Mean Sidereal Time (model consistent with IAU 2000 resolutions).
           Annexe to IERS Conventions 2000, Chapter 5
           The result is the Greenwich Mean Sidereal Time ,in the range 0 to 24 hour
        */

        /* Earth rotation angle at this UT1.*/
        double dF = OrbitMathUtil.X2Y(dJdUT1, 0.0, 1.0);
        double dT1 = dJdUT1 - OrbitConstant.JDJ2000;
        double dERA2000 = Math.PI * 2 * (dF + 0.7790572732640 + 0.00273781191135448 * dT1);
        // double dERA2000 = Math.PI * 2 * ( 0.7790572732640 + 1.00273781191135448 * dT1);
        dERA2000 = OrbitMathUtil.X2Y(dERA2000, 0.0, Math.PI * 2);

        /* Greenwich Mean Sidereal Time, IAU 2000.*/
        double dGMST2000 = dERA2000 + OrbitMathUtil.M2RAD(0.014506 + (4612.15739966 + (1.39667721 + (-0.00009344 + (0.00001882) * JC) * JC) * JC) * JC);
        return OrbitMathUtil.X2Y(OrbitMathUtil.RAD2H(dGMST2000), 0.0, 24.0);
    }

    /**
     * UTC儒略日转TDB儒略日
     *
     * @param dUTC UTC儒略日，单位（天）
     * @return TDB儒略日，单位（天）
     */
    public static Double UTC2TDB(Double dUTC) {
        final double dT_UTCTAI = 37.0 / 86400.0;
        return dUTC + dT_UTCTAI + 32.184 / 86400.0;
    }

    /*========================= MACSOA12: MACSOA_MatCI ==================================*/

    /**
     * 求岁差章动矩阵,即协议天球坐标系(CIS,J2000)到瞬时天球坐标系(CT)的坐标旋转矩阵
     *
     * @param dJdTDB TDB儒略日
     * @return m3CI: 岁差章动矩阵
     */
    public static Float[][] MatCI(double dJdTDB) {
        Float[][] CI = new Float[3][3];
        /* <航天器轨道理论 刘林 p8,p20> */
        double dT = OrbitMathUtil.TJD(dJdTDB);
        double dEpsilA, dZA, dSitaA;
        Float[][] PR = new Float[3][3], MTemp4 = new Float[3][3];

        /*求解岁差矩阵 PR */
        dEpsilA = OrbitMathUtil.M2RAD((2306.2181 + (0.30188 + 0.017998 * dT) * dT) * dT);
        dZA = OrbitMathUtil.M2RAD((2306.2181 + (1.09468 + 0.018203 * dT) * dT) * dT);
        dSitaA = OrbitMathUtil.M2RAD((2004.3109 + (-0.42665 - 0.041833 * dT) * dT) * dT);

        Float[][] MTemp1 = OrbitMathUtil.DCMz(-dEpsilA);
        Float[][] MTemp2 = OrbitMathUtil.DCMy(dSitaA);
        Float[][] MTemp3 = OrbitMathUtil.DCMz(-dZA);
        OrbitMathUtil.MtxPrdMtx(MTemp3, MTemp2, MTemp4, 3, 3, 3);
        OrbitMathUtil.MtxPrdMtx(MTemp4, MTemp1, PR, 3, 3, 3);
        OrbitMathUtil.Cpy(PR, CI);
        return CI;
    }

}
