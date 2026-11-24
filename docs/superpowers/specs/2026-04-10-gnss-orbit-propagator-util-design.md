# GNSS 轨道递推工具类设计

## 概述

创建一个基于 Orekit 库的 GNSS 轨道递推工具类 `GnssOrbitPropagatorUtil`，用于将 ITRF 坐标系下的 GNSS 轨位数据转换为 J2000 坐标系，并进行指定时间范围（72小时）的轨道递推，每分钟生成一次轨位数据输出。

## 需求规格

| 项目 | 规格 |
|------|------|
| 输入坐标系 | ITRF（地固系/ECEF） |
| 输入时间格式 | 北京时间（UTC+8）LocalDateTime |
| 输出坐标系 | ITRF（地固系/ECEF） |
| 输出时间格式 | 北京时间（UTC+8）LocalDateTime |
| 传播器类型 | 数值传播器（NumericalPropagator） |
| 摄动力模型 | J2 摄动 + 大气阻力（简化配置） |
| 卫星参数 | 质量、阻力系数 Cd、迎风面积作为方法参数传入 |
| 递推时长 | 默认 72 小时（可配置） |
| 输出间隔 | 默认每分钟一次（可配置） |
| 输出形式 | List<SatelliteGnssData>（约 4320 个点） |

## 类结构

**类名**：`GnssOrbitPropagatorUtil`
**位置**：`space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/test/GnssOrbitPropagatorUtil.java`

### 核心方法签名

```java
/**
 * 基于 GNSS 数据进行轨道递推，生成指定时间范围内的轨位数据
 * 
 * @param gnssData        输入的 GNSS 数据（ITRF坐标系，北京时间）
 * @param durationHours   递推时长（小时），默认72
 * @param stepMinutes     数据输出间隔（分钟），默认1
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
    double crossSectionArea
)
```

### 辅助方法（可复用）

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
    AbsoluteDate date
)

/**
 * 将 J2000 坐标系下的位置速度转换为 ITRF 坐标系
 * 
 * @param pvJ2000  J2000坐标系下的 PVCoordinates
 * @param date     转换时刻的 AbsoluteDate
 * @return ITRF坐标系下的 PVCoordinates
 */
public static PVCoordinates convertJ2000ToITRF(
    PVCoordinates pvJ2000, 
    AbsoluteDate date
)
```

## 核心处理流程

```
输入 SatelliteGnssData (ITRF, 北京时)
    │
    ▼
[1] 时间转换：北京时 LocalDateTime → AbsoluteDate (UTC)
    使用 AbsoluteDateUtil.utc8ToAbsoluteDate()
    │
    ▼
[2] 坐标转换：ITRF (rx,ry,rz,vx,vy,vz) → J2000 (PVCoordinates)
    使用 convertITRFToJ2000() 方法
    │
    ▼
[3] 创建初始轨道：PVCoordinates + J2000 Frame → CartesianOrbit
    使用 Constants.WGS84_EARTH_MU 作为引力常数
    │
    ▼
[4] 创建数值传播器：
    - NumericalPropagator + ClassicalRungeKuttaIntegrator（步长60秒）
    - 添加 J2 摄动力： HolmesFeatherstoneAttractionModel（2阶0次引力场）
    - 添加大气阻力： DragForce + HarrisPriester 大气模型
    │
    ▼
[5] 循环传播生成数据：
    for (t = 0; t < durationHours*3600; t += stepMinutes*60) {
        SpacecraftState state = propagator.propagate(startDate.shiftedBy(t))
        PVCoordinates pvJ2000 = state.getPVCoordinates(j2000Frame)
        PVCoordinates pvITRF = convertJ2000ToITRF(pvJ2000, state.getDate())
        LocalDateTime beijingTime = AbsoluteDateUtil.toUTC8LocaldateTime(state.getDate())
        构建 SatelliteGnssData 添加到结果列表
    }
    │
    ▼
输出 List<SatelliteGnssData> (ITRF, 北京时)
```

## 坐标系转换实现

### Frame 定义

```java
Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
Frame j2000 = FramesFactory.getEME2000(); // 也称为 GCRF/J2000
```

### ITRF → J2000 转换

```java
Transform transform = itrf.getTransformTo(j2000, date);
PVCoordinates pvJ2000 = transform.transformPVCoordinates(
    new PVCoordinates(positionITRF, velocityITRF)
);
```

### J2000 → ITRF 转换

```java
Transform transform = j2000.getTransformTo(itrf, date);
PVCoordinates pvITRF = transform.transformPVCoordinates(pvJ2000);
```

### 时间转换（复用现有工具类）

```java
// 北京时 → AbsoluteDate
AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(beijingTime);

// AbsoluteDate → 北京时
LocalDateTime beijingTime = AbsoluteDateUtil.toUTC8LocaldateTime(absoluteDate);
```

## 数值传播器配置

### 传播器初始化

```java
// 创建初始轨道（J2000坐标系）
CartesianOrbit initialOrbit = new CartesianOrbit(
    pvJ2000,                      // 位置速度（J2000）
    j2000,                        // J2000 Frame
    startDate,                    // 起始时间
    Constants.WGS84_EARTH_MU      // 地球引力常数
);

// 创建初始状态
SpacecraftState initialState = new SpacecraftState(initialOrbit);

// 创建数值传播器（使用 Runge-Kutta 积分器）
double stepSize = 60.0;  // 积分步长 60秒
NumericalPropagator propagator = new NumericalPropagator(
    new ClassicalRungeKuttaIntegrator(stepSize)
);
propagator.setInitialState(initialState);
```

### J2 摄动力配置

```java
// 使用 2阶0次引力场（仅包含 J2）
UnnormalizedSphericalHarmonicsProvider gravityProvider = 
    GravityFieldFactory.getUnnormalizedProvider(2, 0);
HolmesFeatherstoneAttractionModel j2Force = 
    new HolmesFeatherstoneAttractionModel(itrf, gravityProvider);
propagator.addForceModel(j2Force);
```

### 大气阻力配置

```java
// 使用 HarrisPriester 大气模型
OneAxisEllipsoid earth = OrekitUtil.getSimpleEopEarthModel();
HarrisPriester atmosphere = new HarrisPriester(earth, CelestialBodyFactory.getSun());

// 配置阻力参数
IsotropicDrag dragSensitive = new IsotropicDrag(crossSectionArea, dragCoefficient);
DragForce dragForce = new DragForce(atmosphere, dragSensitive);
propagator.addForceModel(dragForce);
```

## 错误处理

| 错误场景 | 处理方式 |
|---------|---------|
| Orekit 未初始化 | 方法开始时调用 `OrekitUtil.init()` 确保环境初始化 |
| 无效输入时间 | 检查 gnssData.time 是否为 null，抛出 IllegalArgumentException |
| 无效位置速度值 | 检查位置速度是否为零向量或 NaN，抛出 IllegalArgumentException |
| 无效卫星参数 | 检查 mass/cd/area 是否为负值或零，抛出 IllegalArgumentException |
| 传播器计算异常 | 捕获 OrekitException，包装为 RuntimeException 并附带详细信息 |

```java
// 参数校验示例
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
```

## 数据依赖

### 外部依赖

| 依赖 | 来源 | 用途 |
|-----|------|-----|
| Orekit 库 | Maven 依赖 | 轨道力学计算 |
| Orekit 数据文件 | `qx-common-assets/orekit-data-january2024/` | IERS EOP 数据、引力场数据 |
| `SatelliteGnssData` | `sat-common/common-core` | 输入输出数据结构 |
| `AbsoluteDateUtil` | `sat-space-dynamics` | 时间转换 |
| `OrekitUtil` | `sat-space-dynamics` | Orekit 初始化、地球模型 |

### Orekit 包导入清单

```java
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.HarrisPriester;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.PVCoordinates;
import org.orekit.utils.IERSConventions;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.ClassicalRungeKuttaIntegrator;
```

## 测试设计

### 单元测试

创建测试类 `GnssOrbitPropagatorUtilTest`，包含以下测试场景：

| 测试场景 | 测试内容 |
|---------|---------|
| 基本传播测试 | 使用真实 GNSS 数据验证 72 小时传播，检查输出数据数量为 4320 |
| 坐标转换测试 | 验证 ITRF ↔ J2000 转换的正确性（转换后再转回应一致） |
| 时间转换测试 | 验证北京时 ↔ UTC 转换的正确性 |
| 参数校验测试 | 验证无效参数抛出正确的异常 |
| 短时传播测试 | 1 小时传播，验证首尾数据与输入数据的一致性 |

### 测试数据来源

使用项目中已有的测试数据：
- `D:\运维工具\微厘-GNSS-测试数据及说明\C202-GNSS-20260402.xlsx`（参考 SatelliteGnssData.main 中的路径）

### 验证方法

1. **位置连续性验证**：检查相邻数据点的位置差与速度积分是否一致
2. **能量守恒验证**：计算轨道能量变化趋势（J2 + 大气阻力会导致能量下降）
3. **坐标系一致性验证**：验证转换后的数据与 TLE/SGP4 传播结果在合理误差范围内

## 实现限制与注意事项

1. **初始化依赖**：调用前确保 Orekit 数据已加载（工具类内部会自动调用 `OrekitUtil.init()`）
2. **内存占用**：72 小时数据约 4320 个点，每个点约 100 字节，总内存约 0.5MB，在合理范围内
3. **计算耗时**：数值传播器计算 72 小时约需数秒到数十秒，建议在非实时场景使用
4. **精度说明**：J2 + 大气阻力模型为简化配置，长期传播精度有限，适合短时间预报