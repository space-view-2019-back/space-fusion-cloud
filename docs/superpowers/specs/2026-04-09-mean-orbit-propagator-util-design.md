---
name: mean-orbit-propagator-util
description: 平根轨道外推工具类设计文档，基于 J2 摄动模型，使用 Brouwer-Lyddane 和 DSST 两种传播器
type: spec
---

# 平根轨道外推工具类设计文档

## 1. 需求概述

### 1.1 背景

卫星轨道参数通常以平根形式存储（去除了短周期摄动项），需要进行外推计算以获得任意时刻的轨道状态。STK（Systems Tool Kit）是行业标准工具，需要实现与 STK 一致的平根外推算法。

### 1.2 目标

创建一个工具类，实现：
- 基于 J2 摄动模型的平根外推
- 使用 Brouwer-Lyddane 和 DSST 两种传播器
- 输出平根六参数 + 位置速度向量（PVCoordinates）
- 结果与 STK 一致

### 1.3 输入数据示例

历元时刻：2026-01-04 10:43:57 (UTC+8)

| 参数 | 值 |
|------|------|
| 半长轴 a | 7339.61284 km |
| 偏心率 e | 0.000369 |
| 倾角 i | 54.987093 deg |
| 升交点赤经 Ω | 202.06536 deg |
| 近地点幅角 ω | 330.009948 deg |
| 平近点角 M | 185.224015 deg |

### 1.4 验证目标（STK 结果）

外推至 2026-04-02 11:24:01 (UTC+8) 的预期结果：

| 参数 | STK 结果 |
|------|----------|
| 半长轴 a | 7339.573775 km |
| 偏心率 e | 0.000418 |
| 倾角 i | 54.987000 deg |
| 升交点赤经 Ω | 198.471000 deg |
| 近地点幅角 ω | 332.420000 deg |
| 平近点角 M | 253.606000 deg |

## 2. 设计决策

### 2.1 架构方案

采用**方案 A：单一工具类**，创建 `MeanOrbitPropagatorUtil.java`，包含两个核心方法：
- `propagateByBrouwerLyddane()` - Brouwer-Lyddane 解析传播
- `propagateByDSST()` - DSST 半解析传播

理由：符合 KISS 原则，项目现有工具类都是静态方法风格，易于调用和维护。

### 2.2 摄动力模型

- **J2 only**：仅考虑地球非球形项 J2 带谐项
- 与 STK 经典配置一致，适合低精度快速计算

### 2.3 坐标系

- **TOD（True of Date）**：真恒星系，与 STK 常用配置一致
- 使用 IERS_2010 conventions，启用 EOP 修正

### 2.4 时间处理

- 输入：UTC+8 时间格式（LocalDateTime）
- 内部：转换为 UTC 进行 Orekit 计算
- 输出：UTC+8 时间格式

## 3. 组件设计

### 3.1 返回类型 BO 类

**文件路径**：`com.ht.cloud.model.bo.MeanOrbitPropagationResult`

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeanOrbitPropagationResult {

    /** 外推时刻（UTC+8） */
    private LocalDateTime targetTime;

    /** 半长轴 a，单位 km */
    private double semiMajorAxis;

    /** 偏心率 e */
    private double eccentricity;

    /** 倾角 i，单位 deg */
    private double inclination;

    /** 升交点赤经 Ω，单位 deg */
    private double rightAscensionOfAscendingNode;

    /** 近地点幅角 ω，单位 deg */
    private double argumentOfPerigee;

    /** 平近点角 M，单位 deg */
    private double meanAnomaly;

    /** 位置向量 x，单位 m */
    private double x;

    /** 位置向量 y，单位 m */
    private double y;

    /** 位置向量 z，单位 m */
    private double z;

    /** 速度向量 vx，单位 m/s */
    private double vx;

    /** 速度向量 vy，单位 m/s */
    private double vy;

    /** 速度向量 vz，单位 m/s */
    private double vz;
}
```

### 3.2 工具类

**文件路径**：`com.ht.cloud.utils.orbit.MeanOrbitPropagatorUtil`

#### 方法签名

```java
public class MeanOrbitPropagatorUtil {

    /**
     * 使用 Brouwer-Lyddane 解析传播器进行平根外推
     *
     * @param meanOrbit    初始平根轨道参数（历元时刻的平根）
     * @param targetTime   外推目标时刻（UTC+8）
     * @return             外推结果（平根 + PV坐标）
     */
    public static MeanOrbitPropagationResult propagateByBrouwerLyddane(
            BAlnesMeanOrbit meanOrbit,
            LocalDateTime targetTime);

    /**
     * 使用 DSST 半解析传播器进行平根外推
     *
     * @param meanOrbit    初始平根轨道参数（历元时刻的平根）
     * @param targetTime   外推目标时刻（UTC+8）
     * @return             外推结果（平根 + PV坐标）
     */
    public static MeanOrbitPropagationResult propagateByDSST(
            BAlnesMeanOrbit meanOrbit,
            LocalDateTime targetTime);

    /**
     * 批量外推：使用 Brouwer-Lyddane 在多个时刻计算平根
     *
     * @param meanOrbit    初始平根轨道参数
     * @param targetTimes  目标时刻列表（UTC+8）
     * @return             外推结果列表
     */
    public static List<MeanOrbitPropagationResult> propagateByBrouwerLyddaneBatch(
            BAlnesMeanOrbit meanOrbit,
            List<LocalDateTime> targetTimes);

    /**
     * 批量外推：使用 DSST 在多个时刻计算平根
     *
     * @param meanOrbit    初始平根轨道参数
     * @param targetTimes  目标时刻列表（UTC+8）
     * @return             外推结果列表
     */
    public static List<MeanOrbitPropagationResult> propagateByDSSTBatch(
            BAlnesMeanOrbit meanOrbit,
            List<LocalDateTime> targetTimes);
}
```

## 4. 实现逻辑

### 4.1 Brouwer-Lyddane 方法流程

```
1. 时间转换
   - 历元时间: satelliteAt (UTC+8) -> AbsoluteDate (UTC)
   - 目标时间: targetTime (UTC+8) -> AbsoluteDate (UTC)

2. 单位转换
   - a: km -> m (乘以 1000)
   - i, raan, aop, M: deg -> rad (使用 FastMath.toRadians)

3. 构建 KeplerianOrbit（平根）
   - PositionAngleType.MEAN（平近点角）
   - 参考系: TOD (IERSConventions.IERS_2010, EOP=true)
   - mu: Constants.WGS84_EARTH_MU

4. 创建 BrouwerLyddanePropagator
   - 引力场: UnnormalizedProvider(5, 0) - 仅带谐项
   - M2 截断（移除平近点角的短周期项）

5. 执行传播
   - propagator.propagate(targetDate)
   - 获取 SpacecraftState

6. 提取结果
   - 平根: state.getOrbit() -> KeplerianOrbit
   - PV: state.getPVCoordinates() -> 位置/速度向量

7. 返回封装结果
   - 单位转换回 km 和 deg
   - 时间转换回 UTC+8
```

### 4.2 DSST 方法流程

```
1-3. 同 Brouwer-Lyddane（时间转换、单位转换、构建轨道）

4. 创建 DSSTPropagator
   - PropagationType.MEAN（输出平根）
   - 添加摄动力: DSSTZonal(gravityProvider) - 仅带谐项（J2）

5. 执行传播
   - propagator.propagate(targetDate)
   - 使用 state.getOrbit() 获取平根

6-7. 同 Brouwer-Lyddane（提取结果、返回封装）
```

### 4.3 关键差异

| 特性 | Brouwer-Lyddane | DSST |
|------|-----------------|------|
| 类型 | 纯解析 | 半解析 |
| 计算速度 | 快 | 较慢 |
| 精度 | 适中 | 较高 |
| 适用场景 | 短时间外推 | 长时间外推 |

## 5. 依赖关系

### 5.1 外部依赖

- **Orekit**：轨道力学计算库（已在 pom.xml 中配置）
- **Hipparchus**：数学计算库（Orekit 依赖）

### 5.2 内部依赖

- `BAlnesMeanOrbit`：输入数据实体类
- `AbsoluteDateUtil`：时间转换工具类
- `OrekitUtil`：Orekit 初始化（确保 orekit-data 已加载）

## 6. 文件清单

| 文件 | 路径 | 状态 |
|------|------|------|
| MeanOrbitPropagationResult.java | com.ht.cloud.model.bo | 新建 |
| MeanOrbitPropagatorUtil.java | com.ht.cloud.utils.orbit | 新建 |

## 7. 测试验证

### 7.1 验证方法

使用用户提供的测试数据：
- 输入：历元 2026-01-04 10:43:57，平根参数
- 目标：2026-04-02 11:24:01
- 对比：与 STK 结果逐项对比，误差应小于 0.001 deg（角度）和 0.01 km（半长轴）

### 7.2 main 方法测试

在工具类中提供 main 方法进行快速验证测试。