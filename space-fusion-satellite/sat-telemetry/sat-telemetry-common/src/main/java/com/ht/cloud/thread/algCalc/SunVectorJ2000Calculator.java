package com.ht.cloud.thread.algCalc;

import com.ht.cloud.model.vo.orekitCalc.SunVectorJ2000VO;

import java.time.LocalDateTime;

/**
 * J2000(EME2000)坐标系下地球→太阳单位方向矢量本地计算器
 * <p>
 * 用于替代通过 Feign 远程调用 sat-space-dynamics 服务由 Orekit 计算太阳矢量的方案，
 * 避免远程调用网络开销与 Orekit 大内存占用。
 * </p>
 * <p>
 * 实现方式：基于 J2000 平均轨道根数的简化开普勒传播，纯 JDK 实现，
 * 不引入任何第三方依赖（无 Orekit / Hipparchus），不依赖 TLE 数据。
 * </p>
 * <p>
 * 精度：年最大误差 ~0.01°~0.03°（主要源自忽略章动、光行差及行星摄动），
 * 远低于太敏交叉诊断阈值 15°，完全满足业务要求。
 * </p>
 * <p>
 * 算法步骤：
 * <ol>
 *   <li>UTC+8 星上时间 → UTC → TT（TT = UTC + 69.184s）</li>
 *   <li>计算自 J2000 起的儒略世纪数 T = (JD_TT - 2451545) / 36525</li>
 *   <li>计算太阳平近点角 M = 357.52911 + 35999.05029·T - 0.0001537·T² (deg)</li>
 *   <li>解开普勒方程 M = E - e·sin(E) 得偏近点角 E（牛顿迭代）</li>
 *   <li>真近点角 ν = 2·atan2(√(1+e)·sin(E/2), √(1-e)·cos(E/2))</li>
 *   <li>太阳在 J2000 黄道坐标系下的地心黄经 λ = ϖ_J2000 + ν</li>
 *   <li>方向矢量（J2000 黄道）= (cos λ, sin λ, 0)，已归一化</li>
 *   <li>绕 X 轴旋转 +ε_J2000 = 23.43928°，转换至 J2000 赤道坐标系（EME2000）</li>
 * </ol>
 * </p>
 * <p>
 * 参考文献：Jean Meeus, Astronomical Algorithms, 2nd Ed., Chapter 25。
 * </p>
 */
public final class SunVectorJ2000Calculator {

    private SunVectorJ2000Calculator() {
    }

    /** J2000 历元对应的儒略日（TT）：2000-01-01 12:00 TT = JD 2451545.0 */
    private static final double J2000_JD = 2451545.0;

    /** J2000 历元一个儒略世纪的天数 */
    private static final double JULIAN_CENTURY_DAYS = 36525.0;

    /** J2000 黄赤交角（度） */
    private static final double EPS_J2000_DEG = 23.43928;

    /**
     * J2000 太阳近点角（地心黄经，度）：地球近日点黄经 + 180° = 102.937347° + 180°。
     * <p>当太阳位于此黄经时，地球处于近日点（约每年 1 月 3 日前后）。</p>
     */
    private static final double OMEGA_DEG = 282.937347;

    /** TT - UTC 偏移（秒）：TAI-UTC=37s, TT-TAI=32.184s，合计 69.184s（自 2017 起有效） */
    private static final double TT_MINUS_UTC_SEC = 69.184;

    /** UTC+8 时区偏移（小时） */
    private static final int UTC8_OFFSET_HOURS = 8;

    /** 牛顿迭代收敛阈值（rad） */
    private static final double KEPLER_TOL = 1e-12;

    /** 牛顿迭代最大次数 */
    private static final int KEPLER_MAX_ITER = 10;

    /**
     * 根据星上时间（UTC+8）计算 J2000(EME2000) 坐标系下地球指向太阳的单位方向矢量。
     * <p>线程安全：纯函数无共享状态，可在虚拟线程并发调用。</p>
     *
     * @param utc8Time 卫星星上时间（UTC+8），可为 null
     * @return 归一化的太阳方向单位矢量 (x, y, z)；入参为 null 时返回 null
     */
    public static SunVectorJ2000VO calc(LocalDateTime utc8Time) {
        if (utc8Time == null) {
            return null;
        }
        // 1. UTC+8 → UTC → TT（TT = UTC + 69.184s）
        LocalDateTime tt = utc8Time
                .minusHours(UTC8_OFFSET_HOURS)
                .plusNanos((long) (TT_MINUS_UTC_SEC * 1_000_000_000L));

        // 2. J2000 起的儒略世纪数（TT）
        double jdTT = toJulianDay(tt);
        double T = (jdTT - J2000_JD) / JULIAN_CENTURY_DAYS;

        // 3. 太阳平近点角 M（deg，归一化到 [0,360)）
        double mDeg = normalize360(357.52911 + 35999.05029 * T - 0.0001537 * T * T);
        double mRad = Math.toRadians(mDeg);

        // 4. 地球轨道偏心率（随时间略变）
        double e = 0.016708634 - 0.000042037 * T - 0.0000001267 * T * T;

        // 5. 解开普勒方程 M = E - e·sin(E) → 偏近点角 E
        double eRad = solveKepler(mRad, e);

        // 6. 真近点角 ν
        double nuRad = 2.0 * Math.atan2(
                Math.sqrt(1.0 + e) * Math.sin(eRad / 2.0),
                Math.sqrt(1.0 - e) * Math.cos(eRad / 2.0));

        // 7. J2000 黄道坐标系下的太阳地心黄经 λ = ϖ + ν
        double lambdaRad = Math.toRadians(normalize360(OMEGA_DEG + Math.toDegrees(nuRad)));

        // 8. J2000 黄道系方向矢量（已归一化：|dir| = √(cos²λ + sin²λ) = 1）
        double xEcl = Math.cos(lambdaRad);
        double yEcl = Math.sin(lambdaRad);

        // 9. 旋转至 J2000 赤道系（EME2000）：绕 X 轴旋转 +ε_J2000
        double epsRad = Math.toRadians(EPS_J2000_DEG);
        double cosEps = Math.cos(epsRad);
        double sinEps = Math.sin(epsRad);
        return new SunVectorJ2000VO(xEcl, yEcl * cosEps, yEcl * sinEps);
    }

    /**
     * 牛顿迭代求解开普勒方程 M = E - e·sin(E)。
     * <p>初值取 E₀ = M（适用于偏心率 e 较小的行星轨道），实际 3-5 次迭代即达到 1e-12 rad 收敛。</p>
     */
    private static double solveKepler(double mRad, double e) {
        double eRad = mRad;
        for (int i = 0; i < KEPLER_MAX_ITER; i++) {
            double sinE = Math.sin(eRad);
            double cosE = Math.cos(eRad);
            double f = eRad - e * sinE - mRad;
            double fp = 1.0 - e * cosE;
            double delta = f / fp;
            eRad -= delta;
            if (Math.abs(delta) < KEPLER_TOL) {
                break;
            }
        }
        return eRad;
    }

    /** 角度归一化到 [0, 360) */
    private static double normalize360(double deg) {
        double r = deg % 360.0;
        if (r < 0.0) {
            r += 360.0;
        }
        return r;
    }

    /**
     * 公历时间 → 儒略日（连续值，含小数）。
     * <p>适用于 1582-10-15 之后的格里高利历日期，公式参考 Meeus 第 7 章。</p>
     */
    private static double toJulianDay(LocalDateTime dt) {
        int year = dt.getYear();
        int month = dt.getMonthValue();
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        int a = year / 100;
        int b = 2 - a + a / 4;
        double day = dt.getDayOfMonth()
                + dt.getHour() / 24.0
                + dt.getMinute() / 1440.0
                + dt.getSecond() / 86400.0
                + dt.getNano() / 86400.0e9;
        return Math.floor(365.25 * (year + 4716))
                + Math.floor(30.6001 * (month + 1))
                + day + b - 1524.5;
    }
}
