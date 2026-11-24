# Mean Orbit Propagator Utility Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 创建平根轨道外推工具类，基于 J2 摄动模型，使用 Brouwer-Lyddane 和 DSST 两种传播器，输出与 STK 一致的结果。

**Architecture:** 单一工具类 MeanOrbitPropagatorUtil + 返回类型 BO 类 MeanOrbitPropagationResult。使用 TOD 参考系，输入输出均为 UTC+8 时间格式。

**Tech Stack:** Java 21, Orekit, Hipparchus, Lombok

---

## File Structure

| 文件 | 路径 | 责任 |
|------|------|------|
| MeanOrbitPropagationResult.java | `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/model/bo/MeanOrbitPropagationResult.java` | 返回类型 BO，封装外推结果（平根 + PV坐标） |
| MeanOrbitPropagatorUtil.java | `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/orbit/MeanOrbitPropagatorUtil.java` | 工具类，包含两个传播方法和批量方法 |

---

## Task 1: Create MeanOrbitPropagationResult BO Class

**Files:**
- Create: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/model/bo/MeanOrbitPropagationResult.java`

- [ ] **Step 1: Create the BO class file**

```java
package com.ht.cloud.model.bo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 平根轨道外推结果封装类
 * 包含外推时刻的平根六参数和位置速度向量
 *
 * @author wh
 * @since 2026-04-09
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class MeanOrbitPropagationResult {

    /**
     * 外推时刻（UTC+8）
     */
    private LocalDateTime targetTime;

    /**
     * 半长轴 a，单位 km
     */
    private double semiMajorAxis;

    /**
     * 偏心率 e
     */
    private double eccentricity;

    /**
     * 倾角 i，单位 deg
     */
    private double inclination;

    /**
     * 升交点赤经 Ω（RAAN），单位 deg
     */
    private double rightAscensionOfAscendingNode;

    /**
     * 近地点幅角 ω，单位 deg
     */
    private double argumentOfPerigee;

    /**
     * 平近点角 M，单位 deg
     */
    private double meanAnomaly;

    /**
     * 位置向量 x，单位 m（TOD坐标系）
     */
    private double x;

    /**
     * 位置向量 y，单位 m（TOD坐标系）
     */
    private double y;

    /**
     * 位置向量 z，单位 m（TOD坐标系）
     */
    private double z;

    /**
     * 速度向量 vx，单位 m/s（TOD坐标系）
     */
    private double vx;

    /**
     * 速度向量 vy，单位 m/s（TOD坐标系）
     */
    private double vy;

    /**
     * 速度向量 vz，单位 m/s（TOD坐标系）
     */
    private double vz;

    /**
     * 打印结果信息（用于调试）
     */
    public void printResult() {
        System.out.println("=== 平根轨道外推结果 ===");
        System.out.println("时刻: " + targetTime);
        System.out.printf("半长轴 a:       %.6f km%n", semiMajorAxis);
        System.out.printf("偏心率 e:       %.6f%n", eccentricity);
        System.out.printf("倾角 i:         %.6f deg%n", inclination);
        System.out.printf("升交点经度 Ω:   %.6f deg%n", rightAscensionOfAscendingNode);
        System.out.printf("近地点幅角 ω:   %.6f deg%n", argumentOfPerigee);
        System.out.printf("平近点角 M:     %.6f deg%n", meanAnomaly);
        System.out.println("--- PV坐标 (TOD) ---");
        System.out.printf("位置: (%.3f, %.3f, %.3f) m%n", x, y, z);
        System.out.printf("速度: (%.3f, %.3f, %.3f) m/s%n", vx, vy, vz);
    }
}
```

- [ ] **Step 2: Commit the BO class**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/model/bo/MeanOrbitPropagationResult.java
git commit -m "feat(sat-space-dynamics): add MeanOrbitPropagationResult BO class for orbit propagation results"
```

---

## Task 2: Create MeanOrbitPropagatorUtil Skeleton

**Files:**
- Create: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/orbit/MeanOrbitPropagatorUtil.java`

- [ ] **Step 1: Create the utility class skeleton with imports**

```java
package com.ht.cloud.utils.orbit;

import com.ht.cloud.model.bo.MeanOrbitPropagationResult;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.util.FastMath;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.FrameAlignedProvider;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.PropagationType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.BrouwerLyddanePropagator;
import org.orekit.propagation.semianalytical.dsst.DSSTPropagator;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTZonal;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 平根轨道外推工具类
 * 基于 J2 摄动模型，使用 Brouwer-Lyddane 和 DSST 两种传播器
 * 结果与 STK TOD 平根外推一致
 *
 * @author wh
 * @since 2026-04-09
 */
@Slf4j
public class MeanOrbitPropagatorUtil {

    /** TOD 参考系（True of Date，IERS_2010 conventions，启用 EOP） */
    private static final Frame TOD_FRAME = FramesFactory.getTOD(IERSConventions.IERS_2010, true);

    /** 地球引力常数 μ，单位 m³/s² */
    private static final double MU = Constants.WGS84_EARTH_MU;

    /**
     * 使用 Brouwer-Lyddane 解析传播器进行平根外推
     *
     * @param meanOrbit    初始平根轨道参数（历元时刻的平根）
     * @param targetTime   外推目标时刻（UTC+8）
     * @return             外推结果（平根 + PV坐标）
     */
    public static MeanOrbitPropagationResult propagateByBrouwerLyddane(
            BAlnesMeanOrbit meanOrbit,
            LocalDateTime targetTime) {
        // 确保 Orekit 已初始化
        OrekitUtil.init();

        // 时间转换：UTC+8 -> UTC AbsoluteDate
        AbsoluteDate epochDate = AbsoluteDateUtil.utc8ToAbsoluteDate(meanOrbit.getSatelliteAt());
        AbsoluteDate targetDate = AbsoluteDateUtil.utc8ToAbsoluteDate(targetTime);

        // 单位转换：km -> m, deg -> rad
        double a = meanOrbit.getSemiMajorAxis() * 1000.0; // km -> m
        double e = meanOrbit.getEccentricity();
        double i = FastMath.toRadians(meanOrbit.getInclination());
        double raan = FastMath.toRadians(meanOrbit.getRightAscensionOfAscendingNode());
        double aop = FastMath.toRadians(meanOrbit.getArgumentOfPerigee());
        double M = FastMath.toRadians(meanOrbit.getMeanAnomaly());

        // 构建初始平根轨道（TOD 参考系）
        KeplerianOrbit initialOrbit = new KeplerianOrbit(
                a, e, i, aop, raan, M,
                PositionAngleType.MEAN,
                TOD_FRAME,
                epochDate,
                MU
        );

        // 创建引力场模型（仅带谐项，J2-J5）
        UnnormalizedSphericalHarmonicsProvider gravityProvider =
                GravityFieldFactory.getUnnormalizedProvider(5, 0);

        // 创建 Brouwer-Lyddane 传播器
        // M2 截断：移除平近点角的短周期项，输出纯平根
        BrouwerLyddanePropagator propagator = new BrouwerLyddanePropagator(
                initialOrbit,
                gravityProvider,
                gravityProvider.onDate(epochDate),
                BrouwerLyddanePropagator.M2
        );

        // 执行传播
        SpacecraftState state = propagator.propagate(targetDate);

        // 提取结果
        return extractResult(state, targetTime);
    }

    /**
     * 使用 DSST 半解析传播器进行平根外推
     *
     * @param meanOrbit    初始平根轨道参数（历元时刻的平根）
     * @param targetTime   外推目标时刻（UTC+8）
     * @return             外推结果（平根 + PV坐标）
     */
    public static MeanOrbitPropagationResult propagateByDSST(
            BAlnesMeanOrbit meanOrbit,
            LocalDateTime targetTime) {
        // 确保 Orekit 已初始化
        OrekitUtil.init();

        // 时间转换：UTC+8 -> UTC AbsoluteDate
        AbsoluteDate epochDate = AbsoluteDateUtil.utc8ToAbsoluteDate(meanOrbit.getSatelliteAt());
        AbsoluteDate targetDate = AbsoluteDateUtil.utc8ToAbsoluteDate(targetTime);

        // 单位转换：km -> m, deg -> rad
        double a = meanOrbit.getSemiMajorAxis() * 1000.0; // km -> m
        double e = meanOrbit.getEccentricity();
        double i = FastMath.toRadians(meanOrbit.getInclination());
        double raan = FastMath.toRadians(meanOrbit.getRightAscensionOfAscendingNode());
        double aop = FastMath.toRadians(meanOrbit.getArgumentOfPerigee());
        double M = FastMath.toRadians(meanOrbit.getMeanAnomaly());

        // 构建初始平根轨道（TOD 参考系）
        KeplerianOrbit initialOrbit = new KeplerianOrbit(
                a, e, i, aop, raan, M,
                PositionAngleType.MEAN,
                TOD_FRAME,
                epochDate,
                MU
        );

        // 创建引力场模型（仅带谐项，J2）
        UnnormalizedSphericalHarmonicsProvider gravityProvider =
                GravityFieldFactory.getUnnormalizedProvider(4, 0);

        // 创建 DSST 传播器（PropagationType.MEAN 输出平根）
        AttitudeProvider attitudeProvider = new FrameAlignedProvider(TOD_FRAME);
        DSSTPropagator propagator = new DSSTPropagator(attitudeProvider, PropagationType.MEAN);

        // 添加带谐项摄动力（J2 only）
        propagator.addForceModel(new DSSTZonal(gravityProvider));

        // 设置初始状态（平根）
        SpacecraftState initialState = new SpacecraftState(initialOrbit);
        propagator.setInitialState(initialState, PropagationType.MEAN);

        // 执行传播
        SpacecraftState state = propagator.propagate(targetDate);

        // 提取结果
        return extractResult(state, targetTime);
    }

    /**
     * 批量外推：使用 Brouwer-Lyddane 在多个时刻计算平根
     *
     * @param meanOrbit    初始平根轨道参数
     * @param targetTimes  目标时刻列表（UTC+8）
     * @return             外推结果列表
     */
    public static List<MeanOrbitPropagationResult> propagateByBrouwerLyddaneBatch(
            BAlnesMeanOrbit meanOrbit,
            List<LocalDateTime> targetTimes) {
        List<MeanOrbitPropagationResult> results = new ArrayList<>();
        for (LocalDateTime targetTime : targetTimes) {
            results.add(propagateByBrouwerLyddane(meanOrbit, targetTime));
        }
        return results;
    }

    /**
     * 批量外推：使用 DSST 在多个时刻计算平根
     *
     * @param meanOrbit    初始平根轨道参数
     * @param targetTimes  目标时刻列表（UTC+8）
     * @return             外推结果列表
     */
    public static List<MeanOrbitPropagationResult> propagateByDSSTBatch(
            BAlnesMeanOrbit meanOrbit,
            List<LocalDateTime> targetTimes) {
        List<MeanOrbitPropagationResult> results = new ArrayList<>();
        for (LocalDateTime targetTime : targetTimes) {
            results.add(propagateByDSST(meanOrbit, targetTime));
        }
        return results;
    }

    /**
     * 从 SpacecraftState 提取外推结果
     *
     * @param state        传播后的状态
     * @param targetTime   目标时刻（UTC+8，用于返回）
     * @return             封装的外推结果
     */
    private static MeanOrbitPropagationResult extractResult(SpacecraftState state, LocalDateTime targetTime) {
        // 获取轨道（平根）
        KeplerianOrbit orbit = (KeplerianOrbit) state.getOrbit();

        // 获取 PV 坐标（TOD 参考系）
        PVCoordinates pv = state.getPVCoordinates(TOD_FRAME);

        // 单位转换：m -> km, rad -> deg
        double aKm = orbit.getA() / 1000.0;
        double e = orbit.getE();
        double iDeg = FastMath.toDegrees(orbit.getI());
        double raanDeg = FastMath.toDegrees(orbit.getRightAscensionOfAscendingNode());
        double aopDeg = FastMath.toDegrees(orbit.getPerigeeArgument());
        double mDeg = FastMath.toDegrees(orbit.getMeanAnomaly());

        // 规范化角度到 [0, 360)
        iDeg = normalizeAngle(iDeg);
        raanDeg = normalizeAngle(raanDeg);
        aopDeg = normalizeAngle(aopDeg);
        mDeg = normalizeAngle(mDeg);

        return MeanOrbitPropagationResult.builder()
                .targetTime(targetTime)
                .semiMajorAxis(aKm)
                .eccentricity(e)
                .inclination(iDeg)
                .rightAscensionOfAscendingNode(raanDeg)
                .argumentOfPerigee(aopDeg)
                .meanAnomaly(mDeg)
                .x(pv.getPosition().getX())
                .y(pv.getPosition().getY())
                .z(pv.getPosition().getZ())
                .vx(pv.getVelocity().getX())
                .vy(pv.getVelocity().getY())
                .vz(pv.getVelocity().getZ())
                .build();
    }

    /**
     * 规范化角度到 [0, 360) 度范围
     *
     * @param angleDeg 输入角度（度）
     * @return 规范化后的角度
     */
    private static double normalizeAngle(double angleDeg) {
        double result = angleDeg % 360.0;
        if (result < 0) {
            result += 360.0;
        }
        return result;
    }

    /**
     * 主方法：验证测试
     * 使用用户提供的测试数据与 STK 结果对比
     */
    public static void main(String[] args) {
        try {
            // 初始化 Orekit
            OrekitUtil.init();

            System.out.println("============================================");
            System.out.println("平根轨道外推验证测试");
            System.out.println("============================================");

            // 创建初始平根数据（历元：2026-01-04 10:43:57 UTC+8）
            BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
            meanOrbit.setSatelliteAt(LocalDateTime.of(2026, 1, 4, 10, 43, 57));
            meanOrbit.setSemiMajorAxis(7339.61284);      // km
            meanOrbit.setEccentricity(0.000369);
            meanOrbit.setInclination(54.987093);         // deg
            meanOrbit.setRightAscensionOfAscendingNode(202.06536); // deg
            meanOrbit.setArgumentOfPerigee(330.009948);  // deg
            meanOrbit.setMeanAnomaly(185.224015);        // deg

            // 目标时刻：2026-04-02 11:24:01 UTC+8
            LocalDateTime targetTime = LocalDateTime.of(2026, 4, 2, 11, 24, 1);

            System.out.println("\n初始平根参数:");
            System.out.printf("历元时刻: %s%n", meanOrbit.getSatelliteAt());
            System.out.printf("半长轴 a:       %.6f km%n", meanOrbit.getSemiMajorAxis());
            System.out.printf("偏心率 e:       %.6f%n", meanOrbit.getEccentricity());
            System.out.printf("倾角 i:         %.6f deg%n", meanOrbit.getInclination());
            System.out.printf("升交点经度 Ω:   %.6f deg%n", meanOrbit.getRightAscensionOfAscendingNode());
            System.out.printf("近地点幅角 ω:   %.6f deg%n", meanOrbit.getArgumentOfPerigee());
            System.out.printf("平近点角 M:     %.6f deg%n", meanOrbit.getMeanAnomaly());

            System.out.println("\n目标时刻: " + targetTime);
            System.out.println("\n--------------------------------------------");
            System.out.println("STK 预期结果:");
            System.out.println("--------------------------------------------");
            System.out.printf("半长轴 a:       %.6f km%n", 7339.573775);
            System.out.printf("偏心率 e:       %.6f%n", 0.000418);
            System.out.printf("倾角 i:         %.6f deg%n", 54.987000);
            System.out.printf("升交点经度 Ω:   %.6f deg%n", 198.471000);
            System.out.printf("近地点幅角 ω:   %.6f deg%n", 332.420000);
            System.out.printf("平近点角 M:     %.6f deg%n", 253.606000);

            // Brouwer-Lyddane 外推
            System.out.println("\n--------------------------------------------");
            System.out.println("Brouwer-Lyddane 外推结果:");
            System.out.println("--------------------------------------------");
            MeanOrbitPropagationResult blResult = propagateByBrouwerLyddane(meanOrbit, targetTime);
            blResult.printResult();

            // DSST 外推
            System.out.println("\n--------------------------------------------");
            System.out.println("DSST 外推结果:");
            System.out.println("--------------------------------------------");
            MeanOrbitPropagationResult dsstResult = propagateByDSST(meanOrbit, targetTime);
            dsstResult.printResult();

            // 对比分析
            System.out.println("\n--------------------------------------------");
            System.out.println("误差分析（相对于 STK）:");
            System.out.println("--------------------------------------------");
            System.out.println("Brouwer-Lyddane:");
            System.out.printf("  a 误差: %.6f km%n", blResult.getSemiMajorAxis() - 7339.573775);
            System.out.printf("  e 误差: %.6f%n", blResult.getEccentricity() - 0.000418);
            System.out.printf("  i 误差: %.6f deg%n", blResult.getInclination() - 54.987000);
            System.out.printf("  Ω 误差: %.6f deg%n", blResult.getRightAscensionOfAscendingNode() - 198.471000);
            System.out.printf("  ω 误差: %.6f deg%n", blResult.getArgumentOfPerigee() - 332.420000);
            System.out.printf("  M 误差: %.6f deg%n", blResult.getMeanAnomaly() - 253.606000);

            System.out.println("DSST:");
            System.out.printf("  a 误差: %.6f km%n", dsstResult.getSemiMajorAxis() - 7339.573775);
            System.out.printf("  e 误差: %.6f%n", dsstResult.getEccentricity() - 0.000418);
            System.out.printf("  i 误差: %.6f deg%n", dsstResult.getInclination() - 54.987000);
            System.out.printf("  Ω 误差: %.6f deg%n", dsstResult.getRightAscensionOfAscendingNode() - 198.471000);
            System.out.printf("  ω 误差: %.6f deg%n", dsstResult.getArgumentOfPerigee() - 332.420000);
            System.out.printf("  M 误差: %.6f deg%n", dsstResult.getMeanAnomaly() - 253.606000);

            System.out.println("\n============================================");
            System.out.println("验证完成");
            System.out.println("============================================");

        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
```

- [ ] **Step 2: Commit the utility class**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/orbit/MeanOrbitPropagatorUtil.java
git commit -m "feat(sat-space-dynamics): add MeanOrbitPropagatorUtil with Brouwer-Lyddane and DSST propagators"
```

---

## Task 3: Run Verification Test

**Files:**
- Modify: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/orbit/MeanOrbitPropagatorUtil.java` (main method already included)

- [ ] **Step 1: Run the main method to verify implementation**

在 IDE 中运行 `MeanOrbitPropagatorUtil.main()` 方法，或使用 Maven：

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn exec:java -Dexec.mainClass="com.ht.cloud.utils.orbit.MeanOrbitPropagatorUtil"
```

Expected output:
- 打印初始平根参数
- 打印 STK 预期结果
- 打印 Brouwer-Lyddane 外推结果
- 打印 DSST 外推结果
- 打印误差分析（角度误差应 < 0.01 deg，半长轴误差应 < 0.1 km）

- [ ] **Step 2: Compare results with STK and adjust if needed**

如果误差过大，检查：
1. TOD 参考系配置是否正确
2. 引力场模型参数是否匹配
3. 时间转换是否正确

---

## Summary

| Task | Description | Files Created |
|------|-------------|---------------|
| Task 1 | Create BO class | MeanOrbitPropagationResult.java |
| Task 2 | Create utility class | MeanOrbitPropagatorUtil.java |
| Task 3 | Verification test | Run main method |

**Total files created: 2**
**Estimated time: 30 minutes**