package com.ht.cloud.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.dto.formation.FUREQ9_OrbitRaiseTimeResult;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.enums.DeployStageEnum;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;

public class OrbitManeuver {

    static final double MU = 398600.4418 * Math.pow(1e3, 3);
    static final double J2 = 1.08263e-3;
    static final double RE = 6378137.0;

    public static void main(String[] args) {
        System.out.println("====== 4-2数据 TOD平根 ======");

        // 202基准星，203连续过境首次过境结束前的时刻轨道根数
        double ts = 291871441.0; // GNSS-UTC累计秒
//        double[] coeTO = {7339615, 0.000427, 54.987, 198.471, 334.063, 251.964};
//        double[] coe0  = {7021669.056, 0.001284, 54.980, 345.910, 3.438, 19.516};

        double[] coeTO = {7339788.528, 0.000410, 54.987258, 198.516292, 331.497695, 190.152977};
        double[] coe0  = {7021668.961, 0.001284, 54.980061, 345.910048, 3.448235, 19.506401};

        BAlnesMeanOrbit basicOrbit = new BAlnesMeanOrbit();
        basicOrbit.setSemiMajorAxis(coeTO[0]); // km
        basicOrbit.setEccentricity(coeTO[1]);
        basicOrbit.setInclination(coeTO[2]); // deg
        basicOrbit.setRightAscensionOfAscendingNode(coeTO[3]); // deg
        basicOrbit.setArgumentOfPerigee(coeTO[4]); // deg
        basicOrbit.setMeanAnomaly(coeTO[5]); // deg
        basicOrbit.setArgOfLat(OrbitUtil.normalDeg(coeTO[4]+coeTO[5])); // 纬度幅角 = ω + M


        BAlnesMeanOrbit localOrbit = new BAlnesMeanOrbit();
        localOrbit.setSemiMajorAxis(coe0[0]); // km
        localOrbit.setEccentricity(coe0[1]);
        localOrbit.setInclination(coe0[2]); // deg
        localOrbit.setRightAscensionOfAscendingNode(coe0[3]); // deg
        localOrbit.setArgumentOfPerigee(coe0[4]); // deg
        localOrbit.setMeanAnomaly(coe0[5]); // deg
        localOrbit.setArgOfLat(OrbitUtil.normalDeg(coe0[4]+coe0[5])); // 纬度幅角 = ω + M
        localOrbit.setSatelliteAt(LocalDateTimeUtil.parse("2026-04-02 11:24:01", DatePattern.NORM_DATETIME_PATTERN));
        double deltaRAANRef = 90.0,deltaArgOfLatRef = 0;



//        System.out.printf("ts = %.0f%n", ts);
//        System.out.printf("coe_to = [%.3f, %.6f, %.3f, %.3f, %.3f, %.3f]%n",
//                coeTO[0], coeTO[1], coeTO[2], coeTO[3], coeTO[4], coeTO[5]);
//        System.out.printf("coe0   = [%.3f, %.6f, %.3f, %.3f, %.3f, %.3f]%n",
//                coe0[0], coe0[1], coe0[2], coe0[3], coe0[4], coe0[5]);

        // 计算标称轨道
        double[] coeRef = new double[6];
        double[] dRAAN_out = new double[1];
        sec_4_1_8(coeTO, coe0, coeRef, dRAAN_out);

        SatelliteFormationUtil.CalculationResult calculationResult = SatelliteFormationUtil.calculateNominalOrbitIng(localOrbit,basicOrbit,deltaRAANRef,deltaArgOfLatRef);
//        System.out.println(calculationResult.getElements());


        // —— 步骤 1~2：标称轨道与总待升轨半长轴量 Δā_m（m）——
        BAlnesMeanOrbit calcOrbital = calculationResult.getElements();

        OrbitControlPlanConfig planConfig = new  OrbitControlPlanConfig();
        planConfig.setTgtSmaBiasM(200.0);
        planConfig.setBatRaiseCycD(86400);
        planConfig.setBatPlanRaiseM(2000.0);
        planConfig.setRelRaanTolDeg(0.5);
        planConfig.setRaiseTgtPhBiasDeg(0.5);

        // 【单位转换】轨道根数半长轴从 km 转换为 m
        double aM = localOrbit.getSemiMajorAxis() * 1000.0;                         // km -> m：当前轨道半长轴
        double aRefM = calcOrbital.getSemiMajorAxis() * 1000.0;                     // km -> m：标称轨道半长轴
        double tgtSmaBiasM = planConfig.getTgtSmaBiasM();                          // m：升轨目标对标称半长轴的附加偏置 Δā_b
        // 式(16) 待升轨量：Δā_m = ā_TODref + Δā_b - ā_TOD
        double deltaBarAmM = aRefM + tgtSmaBiasM - aM;                              // m：待升轨量


        // 计算升轨时机
        int flag = sec_4_1_11(coeRef, ts, coe0, dRAAN_out[0]);
        System.out.println("\nflag = " + flag);

        System.out.println("\n=== FUREQ9_OrbitRaiseTimeResult ===");
        // 升轨时机计算（内部使用 m 单位统一计算）
        FUREQ9_OrbitRaiseTimeResult fureq9_orbitRaiseTimeResult = SatelliteFormationUtil.calcAscWindow(localOrbit, calculationResult, planConfig,deltaBarAmM);
        if(fureq9_orbitRaiseTimeResult.isAscensionStartFlag()){
        }else{
            //不启动
//            throw  new InvalidParamException(String.format("升轨不启动，预估启止时间为：%s", LocalDateTimeUtil.formatNormal(fureq9_orbitRaiseTimeResult.getManeuverStartTime())));
        }
        System.out.println("\n=== FUREQ9_OrbitRaiseTimeResult ===");
    }

    /**
     * 计算标称轨道根数
     */
    static void sec_4_1_8(double[] coeTO, double[] coe0, double[] coeRef, double[] dRAANOut) {
        System.out.println("\n=== sec_4_1_8 ===");

        double aRef = coeTO[0];
        double eRef = Math.min(0.005, Math.min(coeTO[1], coe0[1]));
        double incRef = coe0[2];
        double dRAANRef = 90.0;
        double RAANRef = (coeTO[3] + dRAANRef) % 360.0;
        double dRAAN = coe0[3] - RAANRef;
        double u0 = coeTO[4] + coeTO[5];
        double duRef = 0.0;
        double uRef = (u0 + duRef) % 360.0;
        double du = u0 - uRef;
        double wRef = coeTO[4];
        double MRef = (uRef - wRef + 360.0) % 360.0;

//        System.out.printf("  a_ref = %.3f%n", aRef);
//        System.out.printf("  e_ref = %.6f%n", eRef);
//        System.out.printf("  inc_ref = %.3f%n", incRef);
//        System.out.printf("  dRAAN_ref = %.1f%n", dRAANRef);
//        System.out.printf("  RAAN_ref = %.3f%n", RAANRef);
//        System.out.printf("  dRAAN = %.6f%n", dRAAN);
//        System.out.printf("  u0 = %.3f%n", u0);
//        System.out.printf("  du_ref = %.1f%n", duRef);
//        System.out.printf("  u_ref = %.3f%n", uRef);
//        System.out.printf("  du = %.1f%n", du);
//        System.out.printf("  w_ref = %.3f%n", wRef);
//        System.out.printf("  M_ref = %.3f%n", MRef);

        coeRef[0] = aRef;
        coeRef[1] = eRef;
        coeRef[2] = incRef;
        coeRef[3] = RAANRef;
        coeRef[4] = wRef;
        coeRef[5] = MRef;
        dRAANOut[0] = dRAAN;

        System.out.printf("  coe_ref = [%.3f, %.6f, %.3f, %.3f, %.3f, %.3f]%n",
                coeRef[0], coeRef[1], coeRef[2], coeRef[3], coeRef[4], coeRef[5]);
    }

    /**
     * 升轨时机判断
     */
    static int sec_4_1_11(double[] coeRef, double ts, double[] coe0, double dRAAN0) {
        System.out.println("\n=== sec_4_1_11 ===");

        double aRef = coeRef[0];
        double eRef = coeRef[1];
        double incRef = coeRef[2];
        System.out.printf("  a_ref = %.3f, e_ref = %.6f, inc_ref = %.3f%n", aRef, eRef, incRef);
        double TRef = calT(aRef);

        double a0 = coe0[0];
        double e0 = coe0[1];
        double inc0 = coe0[2];
        System.out.printf("  a0 = %.3f, e0 = %.6f, inc0 = %.3f%n", a0, e0, inc0);
        double T0 = calT(a0);

        double daB = 200.0; // m
        double da = aRef + daB - a0;
        double daOc = 2000.0;
        double TOc = 86400.0;
        double tm = da / daOc * TOc;

//        System.out.printf("  da_b = %.0f%n", daB);
//        System.out.printf("  da = %.3f%n", da);
//        System.out.printf("  da_oc = %.0f, T_oc = %.0f%n", daOc, TOc);
//        System.out.printf("  tm = %.6f s = %.6f days%n", tm, tm / 86400.0);

        double dotRAAN0 = -1.5 * 360.0 * J2 / T0 * Math.pow(RE / a0, 2) * Math.cos(Math.toRadians(inc0));
        double dotRAANRef = -1.5 * 360.0 * J2 / TRef * Math.pow(RE / aRef, 2) * Math.cos(Math.toRadians(incRef));
        double ddotRAAN = dotRAAN0 - dotRAANRef;
//
//        System.out.printf("  dotRAAN0 = %.10e deg/s%n", dotRAAN0);
//        System.out.printf("  dotRAAN_ref = %.10e deg/s%n", dotRAANRef);
//        System.out.printf("  ddotRAAN = %.10e deg/s%n", ddotRAAN);

        double B = -1.5 * J2 * RE * RE;
        System.out.printf("  B = %.6f%n", B);

        double term1 = -0.4 * B * Math.cos(Math.toRadians(inc0)) / Math.pow(1 - e0 * e0, 2)
                * tm / (aRef - a0)
                * (Math.sqrt(MU / Math.pow(aRef, 5)) - Math.sqrt(MU / Math.pow(a0, 5)));
        double term2 = -B * Math.cos(Math.toRadians(incRef)) / Math.pow(1 - eRef * eRef, 2)
                * Math.sqrt(MU / Math.pow(aRef, 7)) * tm;
        double dRAANRad = term1 + term2;
        double dRAAN = dRAANRad / Math.PI * 180.0;

        System.out.printf("  dRAAN_rad term1 = %.10e%n", term1);
        System.out.printf("  dRAAN_rad term2 = %.10e%n", term2);
        System.out.printf("  dRAAN_rad = %.10e%n", dRAANRad);
        System.out.printf("  dRAAN = %.6f deg%n", dRAAN);

        double dRAANErr = ((dRAAN0 + dRAAN) % 360.0 + 360.0) % 360.0;
        System.out.printf("  dRAAN0 = %.6f%n", dRAAN0);
        System.out.printf("  dRAAN_err = %.6f%n", dRAANErr);

        double RAANerrMax = 0.5;
        int flag;
        if (dRAANErr < RAANerrMax) {
            flag = 1;
        } else {
            flag = 0;
        }
        System.out.printf("  RAANerrMax = %.1f%n", RAANerrMax);
        System.out.printf("  flag = %d%n", flag);

        // 14) 升轨启动时间估算
        if (flag == 1) {
            double tm0 = ts;
            double tmf = tm0 + tm;
            System.out.printf("  [flag=1] tm0 = %.3f, tmf = %.3f%n", tm0, tmf);
        } else {
            double dt = (RAANerrMax - dRAAN0 - dRAAN) / ddotRAAN;
            double dtDay = dt / 86400.0;
            double tm0 = ts + dt;
            double tmf = tm0 + tm;
            System.out.printf("  [flag=0] dt = %.6f s%n", dt);
            System.out.printf("  [flag=0] dt_day = %.6f days%n", dtDay);
            System.out.printf("  [flag=0] tm0 = %.3f%n", tm0);
            System.out.printf("  [flag=0] tmf = %.3f%n", tmf);
        }

        return flag;
    }

    /**
     * 计算轨道周期
     */
    static double calT(double a) {
        double n = Math.sqrt(MU / Math.pow(a, 3));
        double T = 2.0 * Math.PI / n;
        System.out.printf("  cal_T: a=%.3f, n=%.10e, T=%.6f s%n", a, n, T);
        return T;
    }
}

