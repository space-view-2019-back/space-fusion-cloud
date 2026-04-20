package com.ht.cloud.utils.test;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.dto.formation.FUREQ13_InputDTO;
import com.ht.cloud.model.dto.formation.FUREQ13_OrbitControlResultDTO;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.enums.DeployStageEnum;
import com.ht.cloud.utils.OrbitControlIgnitionCalculator;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.utils.JacksonUtil;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SatelliteManeuverTest {

    // 常量定义
    private static final double J2 = 1.08263e-3;
    private static final double Re = 6378137.0;
    private static final double MU = 398600.5 * Math.pow(1e3, 3);

    public static void main(String[] args) {
        // --- 模拟 test_4_1_15 ---

        // 4-22数据 203 TOD平根
        LocalDateTime Ept0 =LocalDateTimeUtil.parse("2026-04-23 03:21:00", DatePattern.NORM_DATETIME_PATTERN);
        double[] coe0 = {7021284.398, 0.002139, 54.977843, 261.508241, 39.297913, 2.487312};

        // 上注截止时间
        LocalDateTime tCMD = LocalDateTimeUtil.parse("2026-04-23 05:05:00", DatePattern.NORM_DATETIME_PATTERN);

        // 计算首次点火起止时刻
        LocalDateTime[] result = sec_4_1_15(Ept0, coe0, tCMD);

        // 打印结果
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        System.out.println("tmp01 (修正后起动时刻): " + result[0].format(formatter));
        System.out.println("tmf01 (修正后关闭时刻): " + result[1].format(formatter));

//
//
//        BAlnesMeanOrbit localOrbit = new BAlnesMeanOrbit();
//        localOrbit.setSemiMajorAxis(coe0[0]/1000); // km
//        localOrbit.setEccentricity(coe0[1]);
//        localOrbit.setInclination(coe0[2]); // deg
//        localOrbit.setRightAscensionOfAscendingNode(coe0[3]); // deg
//        localOrbit.setArgumentOfPerigee(coe0[4]); // deg
//        localOrbit.setMeanAnomaly(coe0[5]); // deg
//        localOrbit.setArgOfLat(OrbitUtil.normalDeg(coe0[4]+coe0[5])); // 纬度幅角 = ω + M
//        localOrbit.setSatelliteAt(LocalDateTimeUtil.parse("2026-04-22 04:35:00", DatePattern.NORM_DATETIME_PATTERN));
//
//
//        LocalDateTime cmdTIme =    LocalDateTimeUtil.parse("2026-04-22 06:22:00", DatePattern.NORM_DATETIME_PATTERN);
//
//        OrbitControlPlanConfig planConfig = JacksonUtil.parseObject("{\"tolTh\":0,\"minRevFirstAuto\":1,\"autoPlanDur\":1,\"emgRptCyc\":2,\"tgtSmaBiasM\":200,\"batRaiseCycD\":86400,\"batPlanRaiseM\":2000,\"raiseTgtPhBiasDeg\":2,\"raiseTgtPhFineHiDeg\":1,\"raiseTgtPhFineLoDeg\":3,\"relRaanTolDeg\":0.5,\"depStage\":0}", OrbitControlPlanConfig.class);
//
//
//        SatelliteExpInfo satelliteExpInfo = JacksonUtil.parseObject("{\"orbitControl\":{\"thrust\":6.67,\"specificImpulse\":851.4,\"maxIgnTime\":\"2400\",\"minIgnTime\":\"0\",\"maxTkOrbits\":10,\"epStartDelay\":\"208\",\"eclipseAllowTime\":\"10\",\"remainingImpulse\":0.0,\"remainingQuality\":0.0,\"remark\":\"\"},\"inOrbit\":{\"tleCode\":\"\",\"domesticCode\":\"\",\"orbitDescription\":\"\"},\"factoryParameters\":{\"satelliteWeight\":139.1191,\"fuelMass\":0.3911,\"windwardArea\":1.9,\"dragCoefficient\":2.2,\"solarPressureArea\":3.6,\"solarPressureCoefficient\":1.0,\"minFuelMass\":0.0,\"taskDescription\":\"\"}}", SatelliteExpInfo.class);
//
//        OrbitControlConfig controlConfig = new OrbitControlConfig();
//
//        FUREQ13_InputDTO fureq13InputDTO =
//                new FUREQ13_InputDTO(localOrbit,planConfig,satelliteExpInfo.getOrbitControl(),satelliteExpInfo.getFactoryParameters(),localOrbit.getSatelliteAt(),cmdTIme);
//        fureq13InputDTO.setDeltaAm(315772.4500000002);
//        FUREQ13_OrbitControlResultDTO resultDTO = OrbitControlIgnitionCalculator.calculate(fureq13InputDTO);
//
//
//        System.out.println(resultDTO);
    }

    /**
     * 核心计算逻辑
     */
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static LocalDateTime[] sec_4_1_15(LocalDateTime Ept0, double[] coe0, LocalDateTime tCMD) {
        double a0 = coe0[0];
        double e0 = coe0[1];
        double inc0 = coe0[2];
        double RAAN0 = coe0[3];
        double w0 = coe0[4];
        double e = coe0[5];

        double lambda0 = e + w0;
        double T0 = cal_T(a0);

        // 打印基础轨道参数
        System.out.printf("a0: %.3f, e0: %.6f, inc0: %.3f\n", a0, e0, inc0);
        System.out.printf("lambda0 (RAAN+w): %.3f\n", lambda0);
        System.out.printf("开普勒周期 T0: %.3f s\n", T0);

        // 考虑J2摄动的轨道周期 Td
        double sinInc = Math.sin(Math.toRadians(inc0));
        double Td = T0 * (1 - 1.5 * J2 * Math.pow(Re, 2) / Math.pow(1 - Math.pow(e0, 2), 2) / Math.pow(a0, 2) * (3 - 2.5 * Math.pow(sinInc, 2)));
        System.out.printf("摄动周期 Td: %.3f s\n", Td);

        double dot_lambda = 360.0 / Td;
        double nu0 = (w0 + 180.0) % 360.0;
        if (nu0 < 0) nu0 += 360.0;
        System.out.printf("dot_lambda: %.6f deg/s, nu0: %.3f\n", dot_lambda, nu0);

        double dta;
        if (lambda0 < nu0) {
            dta = (nu0 - lambda0) / dot_lambda;
        } else {
            dta = (nu0 - lambda0 + 360.0) / dot_lambda;
        }
        System.out.printf("初始 dta: %.3f s\n", dta);

        double dtp_const = 208;
        double maxTp = 2400;




        int k = 0;
        for (int ki = 0; ki <= 1; ki++) {
            k = ki;

            double dta0 = dta + ki * T0;
            // 逻辑判断 k
            LocalDateTime dtaTime = Ept0.plusSeconds((long) dta0);
            LocalDateTime rangeStart = tCMD.plusSeconds((long) (dtp_const + maxTp / 2));
            LocalDateTime rangeEnd = tCMD.plusSeconds((long) dta0);

            if  (dtaTime.isAfter(rangeStart) && dtaTime.isBefore(rangeEnd)) {
                break;
            }
        }
        double dta0 = dta + k * T0;
        System.out.printf("逻辑判断 k: %d, 修正后 dta0: %.3f s\n", k, dta0);


        // 计算点火时刻 tp01 和 tpf1
        int minP = 3;
        double val1 = Math.floor(dta0 - maxTp / 2.0);
        double val2 = Math.floor(dta0 + (minP - 2) * T0 - maxTp / 2.0);
        double maxDta = Math.max(val1, val2);
        System.out.println("maxDta: " + maxDta);

        LocalDateTime tp01 = Ept0.plusSeconds((long) maxDta);
        LocalDateTime tpf1 = tp01.plusSeconds((long) maxTp);
        System.out.println("初步 tp01 (未修地影): " + tp01.format(DF));
        System.out.println("初步 tpf1 (未修地影): " + tpf1.format(DF));

        // 2026-04-23T04:18:49.954 ~ 2026-04-23T04:51:45.686 ,间隔 1975.0s
        // --- 地影数据 ---
        LocalDateTime tu0 = LocalDateTimeUtil.parse("2026-04-23T07:34:02.529", DatePattern.UTC_SIMPLE_MS_PATTERN);
        LocalDateTime tuf = LocalDateTimeUtil.parse("2026-04-23T08:07:02.623", DatePattern.UTC_SIMPLE_MS_PATTERN);
        double dTu = Duration.between(tu0, tuf).getSeconds();
        double dtpmax = 300; // 5 min

        // F1, F2, F3 逻辑
        boolean F1 = dTu > dtpmax;
        boolean F2 = tp01.isBefore(tuf.minusSeconds((long) dtpmax));
        boolean F3 = tpf1.isAfter(tu0.plusSeconds((long) dtpmax));

        System.out.printf("地影判断 -> F1(时长够): %b, F2(在影后): %b, F3(在影前): %b\n", F1, F2, F3);

        double dtp_shift = 0;
        if (F1 && F2 && F3) {
            dtp_shift = Duration.between(tp01, tuf.minusSeconds((long) dtpmax)).getSeconds();
        }
        System.out.printf("地影修正偏移量 dtp_shift: %.1f s\n", dtp_shift);

        LocalDateTime tmp01 = tp01.plusSeconds((long) dtp_shift);
        LocalDateTime tmf01 = tpf1.plusSeconds((long) dtp_shift);

        return new LocalDateTime[]{tmp01, tmf01};
    }

    /**
     * 计算开普勒周期
     */
    public static double cal_T(double a) {
        double n = Math.sqrt(MU / Math.pow(a, 3));
        return 2 * Math.PI / n;
    }
}

