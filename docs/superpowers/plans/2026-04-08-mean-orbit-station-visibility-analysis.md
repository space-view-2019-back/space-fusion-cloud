# MeanOrbitStationVisibilityAnalysisUtil 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 创建基于平根轨道参数进行地面站可见性分析的工具类

**Architecture:** 参考 StationVisibilityAnalysisUtil 的结构，使用 DSSTPropagator 替代 TLEPropagator，复用 ElevationDetector 事件检测机制和 StepHandler 最大仰角计算逻辑

**Tech Stack:** Java, Orekit (DSSTPropagator, ElevationDetector), Hipparchus (DormandPrince853Integrator), Lombok

---

## 文件结构

| 文件 | 操作 | 负责内容 |
|------|------|----------|
| `sat-space-dynamics/src/main/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtil.java` | 创建 | 主工具类，包含分析方法和内部 StepHandler |
| `sat-space-dynamics/src/test/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtilTest.java` | 创建 | 单元测试类 |

---

### Task 1: 创建测试类骨架并编写基础测试

**Files:**
- Create: `sat-space-dynamics/src/test/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtilTest.java`

- [ ] **Step 1: 创建测试类文件**

检查测试目录是否存在，创建测试类骨架：

```java
package com.ht.cloud.utils;

import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BStation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MeanOrbitStationVisibilityAnalysisUtil 单元测试
 */
class MeanOrbitStationVisibilityAnalysisUtilTest {

    @Test
    @DisplayName("测试基本可见性分析 - 单次过境场景")
    void testBasicVisibilityAnalysis() {
        // 构造平根轨道参数（典型LEO轨道）
        BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
        meanOrbit.setSemiMajorAxis(7000.0); // km
        meanOrbit.setEccentricity(0.001);
        meanOrbit.setInclination(98.0); // deg
        meanOrbit.setRightAscensionOfAscendingNode(45.0); // deg
        meanOrbit.setArgumentOfPerigee(0.0); // deg
        meanOrbit.setMeanAnomaly(0.0); // deg
        meanOrbit.setSatelliteAt(LocalDateTime.of(2026, 4, 8, 0, 0, 0));

        // 构造地面站
        BStation station = new BStation();
        station.setId(1L);
        station.setName("测试地面站");
        station.setLongitude(116.0);
        station.setLatitude(40.0);
        station.setAltitude(0.0);
        station.setMinElevation(5.0);

        // 时间范围（分析24小时）
        LocalDateTime startTime = LocalDateTime.of(2026, 4, 8, 0, 0, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 4, 9, 0, 0, 0);

        // 执行分析
        MeanOrbitStationVisibilityAnalysisUtil util = new MeanOrbitStationVisibilityAnalysisUtil();
        List<StationVisibilityResult> results = util.analysisStationByMeanOrbit(meanOrbit, station, startTime, endTime);

        // 验证结果
        assertNotNull(results, "结果不应为null");
        // LEO卫星24小时内应该有多次过境
        assertTrue(results.size() > 0, "LEO卫星24小时内应有过境事件");

        // 验证单个结果的完整性
        if (!results.isEmpty()) {
            StationVisibilityResult firstResult = results.get(0);
            assertNotNull(firstResult.getStartTime(), "开始时间不应为null");
            assertNotNull(firstResult.getEndTime(), "结束时间不应为null");
            assertNotNull(firstResult.getDuration(), "持续时间不应为null");
            assertTrue(firstResult.getDuration() > 0, "持续时间应大于0");
            assertTrue(firstResult.getMaxElevation() >= station.getMinElevation(), "最大仰角应大于等于最低仰角阈值");
        }
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

运行测试确认类不存在导致编译失败：

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn test -Dtest=MeanOrbitStationVisibilityAnalysisUtilTest -q
```

预期：编译失败，提示 `MeanOrbitStationVisibilityAnalysisUtil` 类找不到

---

### Task 2: 创建主工具类 - 基础结构和导入

**Files:**
- Create: `sat-space-dynamics/src/main/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtil.java`

- [ ] **Step 1: 创建类文件基础结构**

```java
package com.ht.cloud.utils;

import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.ode.events.Action;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.hipparchus.util.FastMath;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.FrameAlignedProvider;
import org.orekit.bodies.BodyShape;
import org.orekit.bodies.GeodeticPoint;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.TopocentricFrame;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.PropagationType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.events.ElevationDetector;
import org.orekit.propagation.events.EventDetector;
import org.orekit.propagation.sampling.OrekitFixedStepHandler;
import org.orekit.propagation.semianalytical.dsst.DSSTPropagator;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTTesseral;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTThirdBody;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTZonal;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于平根轨道参数的地面站可见性分析工具类
 *
 * @author wh
 * @since 2026-04-08
 */
@Data
@NoArgsConstructor
@Slf4j
public class MeanOrbitStationVisibilityAnalysisUtil {

    private TopocentricFrame stationFrame;
    private Double preElevation;
    private List<StationVisibilityResult> stationVisibilityResults;
    private int count = 0;
    private boolean isPassing;

    /**
     * 基于平根轨道参数分析地面站可见性
     *
     * @param meanOrbit  平根轨道参数
     * @param station    地面站信息
     * @param startTime  分析开始时间（UTC+8）
     * @param endTime    分析结束时间（UTC+8）
     * @return 可见性分析结果列表
     */
    public List<StationVisibilityResult> analysisStationByMeanOrbit(
            BAlnesMeanOrbit meanOrbit,
            BStation station,
            LocalDateTime startTime,
            LocalDateTime endTime) {
        // 待实现
        return new ArrayList<>();
    }

    /**
     * 步长处理器，用于计算过境期间的最大仰角
     */
    private class StepHandler implements OrekitFixedStepHandler {
        protected boolean isPassedMaxElevation;

        @Override
        public void handleStep(final SpacecraftState s) {
            // 待实现
        }
    }
}
```

- [ ] **Step 2: 运行测试验证编译成功但测试失败**

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn test -Dtest=MeanOrbitStationVisibilityAnalysisUtilTest -q
```

预期：编译成功，测试失败（返回空列表）

---

### Task 3: 实现核心分析方法

**Files:**
- Modify: `sat-space-dynamics/src/main/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtil.java`

- [ ] **Step 1: 实现完整的 analysisStationByMeanOrbit 方法**

替换方法体为完整实现：

```java
public List<StationVisibilityResult> analysisStationByMeanOrbit(
        BAlnesMeanOrbit meanOrbit,
        BStation station,
        LocalDateTime startTime,
        LocalDateTime endTime) {

    /* 初始化公共变量 */
    this.stationVisibilityResults = new ArrayList<>();
    this.count = 0;
    this.isPassing = false;
    this.preElevation = null;

    /* 1. 初始化时间范围 */
    final AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
    final AbsoluteDate endDate = AbsoluteDateUtil.utc8ToAbsoluteDate(endTime);

    /* 2. 从平根构建初始轨道 */
    // 单位转换：km -> m，deg -> rad
    double a = meanOrbit.getSemiMajorAxis() * 1000; // m
    double e = meanOrbit.getEccentricity();
    double i = FastMath.toRadians(meanOrbit.getInclination());
    double raan = FastMath.toRadians(meanOrbit.getRightAscensionOfAscendingNode());
    double aop = FastMath.toRadians(meanOrbit.getArgumentOfPerigee());
    double M = FastMath.toRadians(meanOrbit.getMeanAnomaly());

    AbsoluteDate initialDate = AbsoluteDateUtil.utc8ToAbsoluteDate(meanOrbit.getSatelliteAt());
    double mu = Constants.IERS2010_EARTH_MU;

    /* 3. 参考系: TOD */
    Frame tod = FramesFactory.getTOD(IERSConventions.IERS_2010, true);
    AttitudeProvider attitudeProvider = new FrameAlignedProvider(tod);

    /* 4. 构造初始轨道（平根数） */
    KeplerianOrbit initialOrbit = new KeplerianOrbit(
            a, e, i, aop, raan, M,
            PositionAngleType.MEAN,
            tod,
            initialDate,
            mu
    );

    /* 5. 创建 DSST 传播器 */
    DormandPrince853Integrator integrator =
            new DormandPrince853Integrator(1e-3, 1000.0, 1e-10, 1e-10);

    DSSTPropagator propagator =
            new DSSTPropagator(integrator, PropagationType.MEAN, attitudeProvider);

    /* 6. 添加摄动力模型 */
    UnnormalizedSphericalHarmonicsProvider gravityProvider =
            GravityFieldFactory.getUnnormalizedProvider(8, 8);

    // 地球带谐项
    propagator.addForceModel(new DSSTZonal(gravityProvider, 4, 3, 4));

    // 地球田谐项
    Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
    propagator.addForceModel(new DSSTTesseral(
            itrf,
            Constants.WGS84_EARTH_ANGULAR_VELOCITY,
            gravityProvider,
            8, 8, 4, 8, 8, 8, 4
    ));

    // 第三体引力（太阳、月球）
    propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getSun(), mu));
    propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getMoon(), mu));

    /* 7. 设置初始状态（平根） */
    SpacecraftState initialState = new SpacecraftState(initialOrbit);
    propagator.setInitialState(initialState, PropagationType.MEAN);

    /* 8. 地面站信息 */
    Long stationId = station.getId();
    String stationName = station.getName();
    String taskType = station.getTaskType();
    String providerName = station.getProviderName();

    final double longitude = FastMath.toRadians(station.getLongitude());
    final double latitude = FastMath.toRadians(station.getLatitude());
    final double altitude = station.getAltitude();

    // 最低仰角（默认5度）
    Double minElevation = station.getMinElevation();
    if (minElevation == null) {
        minElevation = 5.0;
    }

    /* 9. Earth and frame */
    final Frame earthFrame = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
    final BodyShape earth = new OneAxisEllipsoid(
            Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
            Constants.WGS84_EARTH_FLATTENING,
            earthFrame
    );

    /* 10. 建立以站点为中心的框架 */
    this.stationFrame = new TopocentricFrame(
            earth,
            new GeodeticPoint(latitude, longitude, altitude),
            stationName
    );

    /* 11. 配置事件检测器 */
    final double maxCheck = 60.0;
    final double threshold = 0.1;
    final double elevationRad = FastMath.toRadians(minElevation);

    final EventDetector stationVisibleEventDetector =
            new ElevationDetector(maxCheck, threshold, this.stationFrame)
                    .withConstantElevation(elevationRad)
                    .withHandler((s, detector, increasing) -> {
                        ++count;
                        LocalDateTime currentTime = AbsoluteDateUtil.toUTC8LocaldateTime(s.getDate());

                        if (increasing && count % 2 == 1) {
                            // 进入可见区域
                            StationVisibilityResult visiblePlan = new StationVisibilityResult();
                            visiblePlan.setTargetName(stationName);
                            visiblePlan.setTargetType(1);
                            visiblePlan.setTargetId(stationId);
                            visiblePlan.setTargetProvider(providerName);
                            visiblePlan.setStartTime(currentTime);
                            visiblePlan.setMinElevation(minElevation);
                            visiblePlan.setTaskType(taskType);
                            stationVisibilityResults.add(visiblePlan);
                            isPassing = true;
                        }

                        if (!increasing && count % 2 == 0) {
                            // 离开可见区域
                            StationVisibilityResult visiblePlan = stationVisibilityResults.get(count / 2 - 1);
                            visiblePlan.setEndTime(currentTime);
                            long seconds = Duration.between(visiblePlan.getStartTime(), visiblePlan.getEndTime()).getSeconds();
                            double durationMinutes = BigDecimal.valueOf(seconds)
                                    .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_DOWN)
                                    .doubleValue();
                            visiblePlan.setDuration(durationMinutes);
                            isPassing = false;
                        }

                        return Action.CONTINUE;
                    });

    /* 12. 给传播器添加事件检测器 */
    propagator.addEventDetector(stationVisibleEventDetector);

    /* 13. 设置步长处理器 */
    final double step = 10;
    propagator.setStepHandler(step, new StepHandler());

    /* 14. 开始传播 */
    propagator.propagate(startDate, endDate);

    return stationVisibilityResults;
}
```

- [ ] **Step 2: 运行测试验证核心功能**

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn test -Dtest=MeanOrbitStationVisibilityAnalysisUtilTest -q
```

预期：测试通过（基本可见性分析）

---

### Task 4: 实现 StepHandler 最大仰角计算

**Files:**
- Modify: `sat-space-dynamics/src/main/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtil.java`

- [ ] **Step 1: 实现完整的 StepHandler.handleStep 方法**

替换 StepHandler 内部类的 handleStep 方法：

```java
private class StepHandler implements OrekitFixedStepHandler {
    protected boolean isPassedMaxElevation;

    @Override
    public void handleStep(final SpacecraftState s) {
        if (!isPassing) {
            return;
        }

        double elevation = FastMath.toDegrees(
                stationFrame.getElevation(
                        s.getPVCoordinates().getPosition(),
                        s.getFrame(),
                        s.getDate()
                )
        );

        if (preElevation == null) {
            preElevation = elevation;
            return;
        }

        if (preElevation > elevation) {
            if (!isPassedMaxElevation) {
                isPassedMaxElevation = true;
                double formattedElevation = Double.parseDouble(String.format("%.2f", elevation));
                // 索引计算：(count - 1) / 2，因为进入事件时 count 已经递增
                int resultIndex = (count - 1) / 2;
                if (resultIndex >= 0 && resultIndex < stationVisibilityResults.size()) {
                    stationVisibilityResults.get(resultIndex).setMaxElevation(formattedElevation);
                }
            }
        } else {
            isPassedMaxElevation = false;
        }

        preElevation = elevation;
    }
}
```

- [ ] **Step 2: 运行测试验证最大仰角计算**

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn test -Dtest=MeanOrbitStationVisibilityAnalysisUtilTest -q
```

预期：测试通过，最大仰角正确计算

---

### Task 5: 添加边界测试

**Files:**
- Modify: `sat-space-dynamics/src/test/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtilTest.java`

- [ ] **Step 1: 添加无过境场景测试**

在测试类中添加新测试方法：

```java
@Test
@DisplayName("测试无过境场景 - 高仰角阈值")
void testNoVisibilityWithHighElevationThreshold() {
    // 构造平根轨道参数
    BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
    meanOrbit.setSemiMajorAxis(7000.0);
    meanOrbit.setEccentricity(0.001);
    meanOrbit.setInclination(98.0);
    meanOrbit.setRightAscensionOfAscendingNode(45.0);
    meanOrbit.setArgumentOfPerigee(0.0);
    meanOrbit.setMeanAnomaly(0.0);
    meanOrbit.setSatelliteAt(LocalDateTime.of(2026, 4, 8, 0, 0, 0));

    // 构造地面站 - 极高仰角阈值
    BStation station = new BStation();
    station.setId(1L);
    station.setName("测试地面站");
    station.setLongitude(116.0);
    station.setLatitude(40.0);
    station.setAltitude(0.0);
    station.setMinElevation(80.0); // 极高阈值，几乎不可能满足

    // 时间范围（分析2小时）
    LocalDateTime startTime = LocalDateTime.of(2026, 4, 8, 0, 0, 0);
    LocalDateTime endTime = LocalDateTime.of(2026, 4, 8, 2, 0, 0);

    // 执行分析
    MeanOrbitStationVisibilityAnalysisUtil util = new MeanOrbitStationVisibilityAnalysisUtil();
    List<StationVisibilityResult> results = util.analysisStationByMeanOrbit(meanOrbit, station, startTime, endTime);

    // 验证结果 - 应该无过境
    assertNotNull(results);
    assertTrue(results.isEmpty() || results.stream().allMatch(r -> r.getMaxElevation() == null || r.getMaxElevation() < 80.0),
            "高仰角阈值下不应有过境事件");
}

@Test
@DisplayName("测试短时间分析 - 可能无过境")
void testShortTimeAnalysis() {
    // 构造平根轨道参数
    BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
    meanOrbit.setSemiMajorAxis(7000.0);
    meanOrbit.setEccentricity(0.001);
    meanOrbit.setInclination(98.0);
    meanOrbit.setRightAscensionOfAscendingNode(45.0);
    meanOrbit.setArgumentOfPerigee(0.0);
    meanOrbit.setMeanAnomaly(0.0);
    meanOrbit.setSatelliteAt(LocalDateTime.of(2026, 4, 8, 0, 0, 0));

    // 构造地面站
    BStation station = new BStation();
    station.setId(1L);
    station.setName("测试地面站");
    station.setLongitude(116.0);
    station.setLatitude(40.0);
    station.setAltitude(0.0);
    station.setMinElevation(5.0);

    // 时间范围（分析30分钟）
    LocalDateTime startTime = LocalDateTime.of(2026, 4, 8, 0, 0, 0);
    LocalDateTime endTime = LocalDateTime.of(2026, 4, 8, 0, 30, 0);

    // 执行分析
    MeanOrbitStationVisibilityAnalysisUtil util = new MeanOrbitStationVisibilityAnalysisUtil();
    List<StationVisibilityResult> results = util.analysisStationByMeanOrbit(meanOrbit, station, startTime, endTime);

    // 验证结果
    assertNotNull(results);
    // 短时间可能无过境，结果可以为空
}
```

- [ ] **Step 2: 运行所有测试**

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn test -Dtest=MeanOrbitStationVisibilityAnalysisUtilTest -q
```

预期：所有测试通过

---

### Task 6: 代码审查和最终验证

**Files:**
- Review: `sat-space-dynamics/src/main/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtil.java`

- [ ] **Step 1: 运行完整测试套件**

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn test -Dtest=MeanOrbitStationVisibilityAnalysisUtilTest
```

预期：所有测试通过，无编译错误

- [ ] **Step 2: 代码格式检查**

确认代码风格与项目一致：
- 导入语句按标准排序
- 注释使用中文（与项目风格一致）
- 方法参数使用完整类型而非简写

- [ ] **Step 3: 确认类可以正常编译**

```bash
cd space-fusion-satellite/sat-space-dynamics
mvn compile -q
```

预期：编译成功

---

## 自检清单

**1. Spec覆盖率检查：**
- ✅ 类名：MeanOrbitStationVisibilityAnalysisUtil
- ✅ 方法签名：analysisStationByMeanOrbit(meanOrbit, station, startTime, endTime)
- ✅ 返回类型：List<StationVisibilityResult>
- ✅ 使用 DSSTPropagator + PropagationType.MEAN
- ✅ 添加完整摄动力模型（Zonal, Tesseral, ThirdBody）
- ✅ 使用 TOD 参考系
- ✅ ElevationDetector 事件检测
- ✅ StepHandler 最大仰角计算
- ✅ 单位转换处理（km->m, deg->rad）
- ✅ 空值处理（minElevation 默认5度）

**2. Placeholder扫描：**
- 无 "TBD", "TODO", "待实现" 等占位符
- 无模糊描述如"添加适当错误处理"

**3. 类型一致性：**
- BAlnesMeanOrbit 字段名与实体类一致（semiMajorAxis, eccentricity, inclination等）
- BStation 字段名与实体类一致（longitude, latitude, altitude, minElevation等）
- StationVisibilityResult 字段名一致（startTime, endTime, duration, maxElevation等）

---

## 执行选项

**Plan complete and saved to `docs/superpowers/plans/2026-04-08-mean-orbit-station-visibility-analysis.md`. Two execution options:**

**1. Subagent-Driven (recommended)** - I dispatch a fresh subagent per task, review between tasks, fast iteration

**2. Inline Execution** - Execute tasks in this session using executing-plans, batch execution with checkpoints for review

**Which approach?**