# GNSS 轨道递推工具类实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 创建 GnssOrbitPropagatorUtil 工具类，实现基于 Orekit 的 GNSS 轨道递推功能。

**Architecture:** 单工具类设计，包含一个核心传播方法和两个坐标系转换辅助方法，使用数值传播器配置 J2 + 大气阻力摄动模型。

**Tech Stack:** Java, Orekit, Hipparchus, Spring Boot

---

## 文件结构

| 文件 | 职责 |
|------|------|
| 创建: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java` | 主工具类，包含坐标转换和轨道传播方法 |
| 创建: `space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java` | 单元测试类 |

---

### Task 1: 创建工具类骨架

**Files:**
- 创建: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java`

- [ ] **Step 1: 创建类文件并添加导入语句**

```java
package com.ht.cloud.utils.test;

import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.ClassicalRungeKuttaIntegrator;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.HarrisPriester;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * GNSS 轨道递推工具类
 * 基于 Orekit 库实现 ITRF 坐标系下的 GNSS 数据轨道递推
 */
public class GnssOrbitPropagatorUtil {

}
```

- [ ] **Step 2: 添加方法签名骨架**

```java
/**
 * 基于 GNSS 数据进行轨道递推，生成指定时间范围内的轨位数据
 */
public static List<SatelliteGnssData> propagateOrbit(
        SatelliteGnssData gnssData,
        int durationHours,
        int stepMinutes,
        double satelliteMass,
        double dragCoefficient,
        double crossSectionArea) {
    // TODO: 实现
    return new ArrayList<>();
}

/**
 * 将 ITRF 坐标系下的位置速度转换为 J2000 坐标系
 */
public static PVCoordinates convertITRFToJ2000(
        Vector3D positionITRF,
        Vector3D velocityITRF,
        AbsoluteDate date) {
    // TODO: 实现
    return null;
}

/**
 * 将 J2000 坐标系下的位置速度转换为 ITRF 坐标系
 */
public static PVCoordinates convertJ2000ToITRF(
        PVCoordinates pvJ2000,
        AbsoluteDate date) {
    // TODO: 实现
    return null;
}
```

- [ ] **Step 3: Commit 骨架文件**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java
git commit -m "feat: add GnssOrbitPropagatorUtil skeleton"
```

---

### Task 2: 实现坐标转换方法 convertITRFToJ2000

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java`

- [ ] **Step 1: 实现 convertITRFToJ2000 方法**

```java
/**
 * 将 ITRF 坐标系下的位置速度转换为 J2000 坐标系
 *
 * @param positionITRF  ITRF坐标系下的位置（m）
 * @param velocityITRF  ITRF坐标系下的速度（m/s）
 * @param date          转换时刻的 AbsoluteDate
 * @return J2000坐标系下的 PVCoordinates
 */
public static PVCoordinates convertITRFToJ2000(
        Vector3D positionITRF,
        Vector3D velocityITRF,
        AbsoluteDate date) {
    // 获取坐标系
    Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
    Frame j2000 = FramesFactory.getEME2000();

    // 创建 ITRF 下的 PVCoordinates
    PVCoordinates pvITRF = new PVCoordinates(positionITRF, velocityITRF);

    // 获取转换并执行
    Transform transform = itrf.getTransformTo(j2000, date);
    return transform.transformPVCoordinates(pvITRF);
}
```

- [ ] **Step 2: Commit 坐标转换方法**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java
git commit -m "feat: implement convertITRFToJ2000 method"
```

---

### Task 3: 实现坐标转换方法 convertJ2000ToITRF

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java`

- [ ] **Step 1: 实现 convertJ2000ToITRF 方法**

```java
/**
 * 将 J2000 坐标系下的位置速度转换为 ITRF 坐标系
 *
 * @param pvJ2000  J2000坐标系下的 PVCoordinates
 * @param date     转换时刻的 AbsoluteDate
 * @return ITRF坐标系下的 PVCoordinates
 */
public static PVCoordinates convertJ2000ToITRF(
        PVCoordinates pvJ2000,
        AbsoluteDate date) {
    // 获取坐标系
    Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
    Frame j2000 = FramesFactory.getEME2000();

    // 获取转换并执行
    Transform transform = j2000.getTransformTo(itrf, date);
    return transform.transformPVCoordinates(pvJ2000);
}
```

- [ ] **Step 2: Commit 坐标转换方法**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java
git commit -m "feat: implement convertJ2000ToITRF method"
```

---

### Task 4: 实现参数校验逻辑

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java`

- [ ] **Step 1: 在 propagateOrbit 方法开头添加参数校验**

替换 propagateOrbit 方法的骨架实现，添加参数校验：

```java
/**
 * 基于 GNSS 数据进行轨道递推，生成指定时间范围内的轨位数据
 *
 * @param gnssData        输入的 GNSS 数据（ITRF坐标系，北京时间）
 * @param durationHours   递推时长（小时）
 * @param stepMinutes     数据输出间隔（分钟）
 * @param satelliteMass   卫星质量（kg）
 * @param dragCoefficient 阻力系数 Cd（无量纲）
 * @param crossSectionArea 迎风面积（m²）
 * @return List<SatelliteGnssData> 递推生成的轨位数据列表（ITRF坐标系，北京时间）
 */
public static List<SatelliteGnssData> propagateOrbit(
        SatelliteGnssData gnssData,
        int durationHours,
        int stepMinutes,
        double satelliteMass,
        double dragCoefficient,
        double crossSectionArea) {

    // 参数校验
    Objects.requireNonNull(gnssData, "GNSS data cannot be null");
    Objects.requireNonNull(gnssData.getTime(), "GNSS time cannot be null");
    if (satelliteMass <= 0) {
        throw new IllegalArgumentException("Satellite mass must be positive");
    }
    if (dragCoefficient <= 0) {
        throw new IllegalArgumentException("Drag coefficient must be positive");
    }
    if (crossSectionArea <= 0) {
        throw new IllegalArgumentException("Cross section area must be positive");
    }
    if (durationHours <= 0) {
        throw new IllegalArgumentException("Duration hours must be positive");
    }
    if (stepMinutes <= 0) {
        throw new IllegalArgumentException("Step minutes must be positive");
    }

    // 确保 Orekit 初始化
    OrekitUtil.init();

    List<SatelliteGnssData> result = new ArrayList<>();
    // TODO: 实现传播逻辑
    return result;
}
```

- [ ] **Step 2: Commit 参数校验逻辑**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java
git commit -m "feat: add parameter validation in propagateOrbit"
```

---

### Task 5: 实现传播器初始化和摄动力配置

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java`

- [ ] **Step 1: 在 propagateOrbit 方法中添加传播器创建逻辑**

在参数校验之后，添加传播器初始化代码：

```java
    // 确保 Orekit 初始化
    OrekitUtil.init();

    // 时间转换：北京时 -> UTC AbsoluteDate
    AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssData.getTime());

    // 坐标转换：ITRF -> J2000
    Vector3D positionITRF = new Vector3D(gnssData.getRx(), gnssData.getRy(), gnssData.getRz());
    Vector3D velocityITRF = new Vector3D(gnssData.getVx(), gnssData.getVy(), gnssData.getVz());
    PVCoordinates pvJ2000 = convertITRFToJ2000(positionITRF, velocityITRF, startDate);

    // 获取坐标系
    Frame j2000 = FramesFactory.getEME2000();
    Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);

    // 创建初始轨道（J2000坐标系）
    CartesianOrbit initialOrbit = new CartesianOrbit(
            pvJ2000,
            j2000,
            startDate,
            Constants.WGS84_EARTH_MU
    );

    // 创建初始状态
    SpacecraftState initialState = new SpacecraftState(initialOrbit);

    // 创建数值传播器（使用 Runge-Kutta 积分器，步长 60秒）
    double stepSize = 60.0;
    NumericalPropagator propagator = new NumericalPropagator(
            new ClassicalRungeKuttaIntegrator(stepSize)
    );
    propagator.setInitialState(initialState);

    // 添加 J2 摄动力（使用 2阶0次引力场）
    UnnormalizedSphericalHarmonicsProvider gravityProvider =
            GravityFieldFactory.getUnnormalizedProvider(2, 0);
    HolmesFeatherstoneAttractionModel j2Force =
            new HolmesFeatherstoneAttractionModel(itrf, gravityProvider);
    propagator.addForceModel(j2Force);

    // 添加大气阻力（使用 HarrisPriester 大气模型）
    OneAxisEllipsoid earth = OrekitUtil.getSimpleEopEarthModel();
    HarrisPriester atmosphere = new HarrisPriester(earth, CelestialBodyFactory.getSun());
    IsotropicDrag dragSensitive = new IsotropicDrag(crossSectionArea, dragCoefficient);
    DragForce dragForce = new DragForce(atmosphere, dragSensitive);
    propagator.addForceModel(dragForce);

    List<SatelliteGnssData> result = new ArrayList<>();
    // TODO: 实现循环传播逻辑
    return result;
```

- [ ] **Step 2: Commit 传播器初始化逻辑**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java
git commit -m "feat: add propagator initialization and force models"
```

---

### Task 6: 实现循环传播生成数据逻辑

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java`

- [ ] **Step 1: 实现循环传播和数据生成**

替换最后的 TODO 部分，添加循环传播逻辑：

```java
    List<SatelliteGnssData> result = new ArrayList<>();

    // 计算总传播时间（秒）和步长（秒）
    double totalDurationSeconds = durationHours * 3600.0;
    double stepSeconds = stepMinutes * 60.0;

    // 循环传播生成数据
    for (double t = 0; t <= totalDurationSeconds; t += stepSeconds) {
        // 传播到当前时刻
        AbsoluteDate currentDate = startDate.shiftedBy(t);
        SpacecraftState state = propagator.propagate(currentDate);

        // 获取 J2000 坐标系下的位置速度
        PVCoordinates pvCurrentJ2000 = state.getPVCoordinates(j2000);

        // 转换为 ITRF 坐标系
        PVCoordinates pvCurrentITRF = convertJ2000ToITRF(pvCurrentJ2000, currentDate);

        // 转换为北京时
        LocalDateTime beijingTime = AbsoluteDateUtil.toUTC8LocaldateTime(currentDate);

        // 构建 SatelliteGnssData
        SatelliteGnssData dataPoint = new SatelliteGnssData(
                beijingTime,
                pvCurrentITRF.getPosition().getX(),
                pvCurrentITRF.getPosition().getY(),
                pvCurrentITRF.getPosition().getZ(),
                pvCurrentITRF.getVelocity().getX(),
                pvCurrentITRF.getVelocity().getY(),
                pvCurrentITRF.getVelocity().getZ()
        );

        result.add(dataPoint);
    }

    return result;
```

- [ ] **Step 2: Commit 完整传播逻辑**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java
git commit -m "feat: complete propagateOrbit implementation"
```

---

### Task 7: 创建测试类骨架

**Files:**
- 创建: `space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java`

- [ ] **Step 1: 创建测试类骨架**

```java
package com.ht.cloud.utils.test;

import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.PVCoordinates;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GnssOrbitPropagatorUtil 单元测试
 */
class GnssOrbitPropagatorUtilTest {

    @BeforeAll
    static void initOrekit() {
        OrekitUtil.init();
    }

}
```

- [ ] **Step 2: Commit 测试骨架**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java
git commit -m "test: add GnssOrbitPropagatorUtilTest skeleton"
```

---

### Task 8: 实现坐标转换测试

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java`

- [ ] **Step 1: 添加坐标转换测试方法**

```java
    @Test
    void testCoordinateTransformRoundTrip() {
        // 准备测试数据
        LocalDateTime beijingTime = LocalDateTime.of(2026, 4, 10, 12, 0, 0);
        AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(beijingTime);

        // ITRF 下的位置速度（示例值，约 700km 高度轨道）
        Vector3D positionITRF = new Vector3D(6378000 + 700000, 0, 0);  // 约 7078km
        Vector3D velocityITRF = new Vector3D(0, 7500, 0);  // 约 7.5km/s

        // ITRF -> J2000
        PVCoordinates pvJ2000 = GnssOrbitPropagatorUtil.convertITRFToJ2000(
                positionITRF, velocityITRF, date);
        assertNotNull(pvJ2000);

        // J2000 -> ITRF（转回）
        PVCoordinates pvITRFBack = GnssOrbitPropagatorUtil.convertJ2000ToITRF(
                pvJ2000, date);
        assertNotNull(pvITRFBack);

        // 验证位置差异在合理范围内（由于地球自转，ITRF 坐标会有差异）
        // 转回后的位置应该接近原始位置（考虑到地球自转补偿）
        Vector3D positionBack = pvITRFBack.getPosition();
        double positionDiff = Vector3D.distance(positionITRF, positionBack);
        // 允许一定误差（地球自转在短时间内影响较小）
        assertTrue(positionDiff < 1000, "Position difference should be small: " + positionDiff);

        // 验证速度差异
        Vector3D velocityBack = pvITRFBack.getVelocity();
        double velocityDiff = Vector3D.distance(velocityITRF, velocityBack);
        assertTrue(velocityDiff < 10, "Velocity difference should be small: " + velocityDiff);
    }
```

- [ ] **Step 2: Commit 坐标转换测试**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java
git commit -m "test: add coordinate transform test"
```

---

### Task 9: 实现参数校验测试

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java`

- [ ] **Step 1: 添加参数校验测试方法**

```java
    @Test
    void testParameterValidationNullGnssData() {
        assertThrows(NullPointerException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        null, 72, 1, 100, 2.0, 0.5));
    }

    @Test
    void testParameterValidationNullTime() {
        SatelliteGnssData gnssData = new SatelliteGnssData();
        gnssData.setRx(7000000);
        gnssData.setRy(0);
        gnssData.setRz(0);
        gnssData.setVx(0);
        gnssData.setVy(7500);
        gnssData.setVz(0);
        // time 为 null

        assertThrows(NullPointerException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, 100, 2.0, 0.5));
    }

    @Test
    void testParameterValidationNegativeMass() {
        SatelliteGnssData gnssData = new SatelliteGnssData(
                LocalDateTime.of(2026, 4, 10, 12, 0, 0),
                7000000, 0, 0, 0, 7500, 0);

        assertThrows(IllegalArgumentException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, -100, 2.0, 0.5));
    }

    @Test
    void testParameterValidationZeroCd() {
        SatelliteGnssData gnssData = new SatelliteGnssData(
                LocalDateTime.of(2026, 4, 10, 12, 0, 0),
                7000000, 0, 0, 0, 7500, 0);

        assertThrows(IllegalArgumentException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, 100, 0, 0.5));
    }

    @Test
    void testParameterValidationNegativeArea() {
        SatelliteGnssData gnssData = new SatelliteGnssData(
                LocalDateTime.of(2026, 4, 10, 12, 0, 0),
                7000000, 0, 0, 0, 7500, 0);

        assertThrows(IllegalArgumentException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, 100, 2.0, -0.5));
    }
```

- [ ] **Step 2: Commit 参数校验测试**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java
git commit -m "test: add parameter validation tests"
```

---

### Task 10: 实现基本传播测试

**Files:**
- 修改: `space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java`

- [ ] **Step 1: 添加短时传播测试方法**

```java
    @Test
    void testShortPropagation() {
        // 使用 1 小时传播测试基本功能
        LocalDateTime beijingTime = LocalDateTime.of(2026, 4, 10, 12, 0, 0);
        SatelliteGnssData gnssData = new SatelliteGnssData(
                beijingTime,
                7000000, 0, 0,  // 约 700km 高度
                0, 7500, 0      // 约 7.5km/s 速度
        );

        // 传播 1 小时，每分钟一个点
        List<SatelliteGnssData> result = GnssOrbitPropagatorUtil.propagateOrbit(
                gnssData, 1, 1, 100, 2.0, 0.5);

        // 验证输出数量：1小时 = 60分钟 + 1个起始点 = 61个点
        assertEquals(61, result.size());

        // 验证第一个点与输入一致
        SatelliteGnssData firstPoint = result.get(0);
        assertEquals(beijingTime, firstPoint.getTime());
        // 位置差异应很小（ITRF 坐标系转换会有微小差异）
        double posDiff = Math.sqrt(
                Math.pow(gnssData.getRx() - firstPoint.getRx(), 2) +
                Math.pow(gnssData.getRy() - firstPoint.getRy(), 2) +
                Math.pow(gnssData.getRz() - firstPoint.getRz(), 2));
        assertTrue(posDiff < 100, "First point position difference: " + posDiff);

        // 验证时间递增
        for (int i = 1; i < result.size(); i++) {
            LocalDateTime prevTime = result.get(i - 1).getTime();
            LocalDateTime currTime = result.get(i).getTime();
            assertTrue(currTime.isAfter(prevTime),
                    "Time should increase: prev=" + prevTime + ", curr=" + currTime);
        }
    }
```

- [ ] **Step 2: Commit 基本传播测试**

```bash
git add space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtilTest.java
git commit -m "test: add short propagation test"
```

---

### Task 11: 运行完整测试验证

- [ ] **Step 1: 运行所有测试**

```bash
cd space-fusion-satellite/sat-space-dynamics && mvn test -Dtest=GnssOrbitPropagatorUtilTest -q
```

预期输出：所有测试通过

- [ ] **Step 2: 验证完整传播功能（可选的手动测试）**

在测试类中添加 main 方法进行 72 小时完整传播验证：

```java
    public static void main(String[] args) {
        OrekitUtil.init();

        LocalDateTime beijingTime = LocalDateTime.of(2026, 4, 10, 12, 0, 0);
        SatelliteGnssData gnssData = new SatelliteGnssData(
                beijingTime,
                7000000, 0, 0,
                0, 7500, 0
        );

        System.out.println("开始 72 小时传播测试...");
        long startTime = System.currentTimeMillis();

        List<SatelliteGnssData> result = GnssOrbitPropagatorUtil.propagateOrbit(
                gnssData, 72, 1, 100, 2.0, 0.5);

        long endTime = System.currentTimeMillis();
        System.out.println("传播完成，耗时: " + (endTime - startTime) + " ms");
        System.out.println("输出数据点数: " + result.size());

        // 验证数据点数：72小时 = 4320分钟 + 1个起始点 = 4321个点
        System.out.println("预期数据点数: 4321");
        System.out.println("验证结果: " + (result.size() == 4321 ? "通过" : "失败"));
    }
```

---

## 实现完成确认

- [ ] 所有测试通过
- [ ] 代码已提交到 git
- [ ] 功能可正常使用