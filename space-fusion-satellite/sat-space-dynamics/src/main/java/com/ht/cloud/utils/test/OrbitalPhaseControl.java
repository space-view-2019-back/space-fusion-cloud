package com.ht.cloud.utils.test;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;

import java.time.LocalDateTime;
import java.time.Duration;
import java.time.temporal.ChronoUnit;

public class OrbitalPhaseControl {

    public static void main(String[] args) {
        test_4_1_13_pFlag();
    }

    public static void test_4_1_13_pFlag() {
        // 4-23 0点
        LocalDateTime Ept = LocalDateTimeUtil.parse("2026-04-23 14:05:03", DatePattern.NORM_DATETIME_PATTERN);
        // coe0: 当前轨道
        double[] coe0 = {7025686.1, 0.001815, 54.9861, 259.8616, 50.4089, 108.2072};
        // coe_to: 目标轨道
        double[] coe_to = {7027959.5, 0.001702, 54.9861, 259.8682, 53.6313, 97.2462};

        // 计算标称轨道
        CoeResult coeRefRes = sec_4_1_8(coe_to, coe0);

        // 计算升轨时机
        PhaseFlagResult flagRes = sec_4_1_13(coeRefRes.coeRef, Ept, coe0);

        System.out.println("Flag = " + flagRes.flag);
        System.out.println("升轨时间 tm0p = " + flagRes.tm0p);
    }

    public static class CoeResult {
        public double[] coeRef;
        public double dRAAN;
        public CoeResult(double[] coeRef, double dRAAN) {
            this.coeRef = coeRef;
            this.dRAAN = dRAAN;
        }
    }

    public static CoeResult sec_4_1_8(double[] coe_to, double[] coe0) {
        double a_ref = coe_to[0];
        double e_ref = Math.min(Math.min(0.005, coe_to[1]), coe0[1]);
        double inc_ref = coe0[2];
        double dRAAN_ref = 90;
        double RAAN_ref = (coe_to[3] + dRAAN_ref) % 360;
        double dRAAN = coe0[3] - RAAN_ref;
        double u0 = coe_to[4] + coe_to[5];
        double du_ref = 0;
        double u_ref = (u0 + du_ref) % 360;
        double du = u0 - u_ref;
        double w_ref = coe_to[4];
        double M_ref = (u_ref - w_ref + 360) % 360;

        double[] coe_ref = {a_ref, e_ref, inc_ref, RAAN_ref, w_ref, M_ref};

        System.out.println("=== sec_4_1_8 输出 ===");
        System.out.printf("a_ref=%.3f, e_ref=%.6f, inc_ref=%.3f, RAAN_ref=%.3f, w_ref=%.3f, M_ref=%.3f\n",
                a_ref, e_ref, inc_ref, RAAN_ref, w_ref, M_ref);
        System.out.println("=====================");

        return new CoeResult(coe_ref, dRAAN);
    }

    public static class PhaseFlagResult {
        public int flag;
        public LocalDateTime tm0p;
        public PhaseFlagResult(int flag, LocalDateTime tm0p) {
            this.flag = flag;
            this.tm0p = tm0p;
        }
    }

    public static PhaseFlagResult sec_4_1_13(double[] coe_ref, LocalDateTime Ept, double[] coe0) {
        double a_ref = coe_ref[0];
        double inc_ref = coe_ref[2];
        double T_ref = cal_T(a_ref);
        double w_ref = coe_ref[4];
        double M_ref = coe_ref[5];
        double u_ref = w_ref + M_ref;

        double a0 = coe0[0];
        double inc0 = coe0[2];
        double T0 = cal_T(a0);
        double w0 = coe0[4];
        double M0 = coe0[5];
        double u0 = w0 + M0;

        double du = u0 - u_ref;
        du = (du % 360 + 360) % 360 - 360;

        double dot_u0 = dot_lambda(a0, inc0, T0);
        double dot_uref = dot_lambda(a_ref, inc_ref, T_ref);
        double ddot_u = dot_u0 - dot_uref;

        double da_b = 200;
        double dam = a_ref + da_b - a0;

        double da_oc = 2000;
        double T_oc = 86400;
        double tm = dam / da_oc * T_oc;

        double tpc = du / (-ddot_u) - tm / 2;
        double tpc_day = tpc / 86400;

        int Flag;
        LocalDateTime tm0p;
        if (tpc_day < 2) {
            Flag = 1;
            tm0p = Ept.plus((long)tpc, ChronoUnit.SECONDS);
        } else {
            Flag = 0;
            tm0p = null;
        }

        System.out.println("=== sec_4_1_13 输出 ===");
        System.out.printf("u0=%.3f, u_ref=%.3f, du=%.3f\n", u0, u_ref, du);
        System.out.printf("dot_u0=%.6f, dot_uref=%.6f, ddot_u=%.6f\n", dot_u0, dot_uref, ddot_u);
        System.out.printf("dam=%.3f, tm=%.3f, tpc=%.3f, tpc_day=%.3f\n", dam, tm, tpc, tpc_day);
        System.out.printf("Flag=%d, tm0p=%s\n", Flag, tm0p);
        System.out.println("=======================");

        return new PhaseFlagResult(Flag, tm0p);
    }

    public static double cal_T(double a) {
        double mu = 398600.4418e9;
        double n = Math.sqrt(mu / Math.pow(a, 3));
        return 2 * Math.PI / n;
    }

    public static double dot_lambda(double a, double inc, double T) {
        double J2 = 1.08263e-3;
        double Re = 6378137;
        return 360 / T * (1 + 1.5 * J2 * Math.pow(Re / a, 2) * (4 * Math.pow(Math.cos(Math.toRadians(inc)), 2) - 1));
    }
}
