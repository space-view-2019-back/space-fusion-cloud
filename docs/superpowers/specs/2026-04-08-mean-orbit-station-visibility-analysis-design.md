---
name: MeanOrbitStationVisibilityAnalysisUtil
description: 基于平根轨道参数进行地面站可见性分析的工具类设计
type: spec
---

# MeanOrbitStationVisibilityAnalysisUtil 设计文档

**创建日期**: 2026-04-08
**作者**: Claude (辅助设计)
**状态**: 待审核

---

## 1. 需求概述

### 1.1 背景

现有的 `StationVisibilityAnalysisUtil` 类基于 TLE（两行数）进行卫星对地面站的可见性分析。但在某些场景下，系统仅有平根轨道参数（BAlnesMeanOrbit），而非 TLE 数据，因此需要一个新的工具类支持基于平根的可见性分析。

### 1.2 目标

创建 `MeanOrbitStationVisibilityAnalysisUtil` 类，基于输入的平根轨道参数、地面站信息和时间范围，计算卫星对该地面站的可见性窗口，返回每次过境的详细信息。

### 1.3 输入参数

| 参数 | 类型 | 说明 |
|------|------|------|
| meanOrbit | BAlnesMeanOrbit | 平根轨道参数（半长轴、偏心率、倾角等） |
| station | BStation | 地面站信息（经纬高、最低仰角等） |
| startTime | LocalDateTime | 分析开始时间（UTC+8） |
| endTime | LocalDateTime | 分析结束时间（UTC+8） |

### 1.4 输出结果

返回 `List<StationVisibilityResult>`，包含每次过境的详细信息：
- 目标名称（地面站名称）
- 开始时间、结束时间
- 持续时间（分钟）
- 最大仰角、最小仰角
- 目标类型、目标ID等

---

## 2. 技术方案

### 2.1 轨道传播器选择

**选用 DSSTPropagator（半解析传播器）**

**原因**：
- DSSTPropagator 支持 PropagationType.MEAN 模式，输入输出均为平根数
- 考虑完整的摄动力模型，精度高，适合长时间预报
- 项目中已有使用 DSSTPropagator 的成熟代码（SatelliteFormationUtil.todPropagator）

**摄动力模型配置**：
- DSSTZonal：地球带谐项（J2-J8），maxDegreeJ2Squared=4, maxDegreeJ2=8, maxEccPow=4
- DSSTTesseral：地球田谐项，考虑地球自转
- DSSTThirdBody：第三体引力（太阳、月球）

### 2.2 参考系选择

使用 TOD（True of Date）参考系：
- 与平根参数的时间属性对应
- 需通过 FramesFactory.getTOD(IERSConventions.IERS_2010, true) 获取

### 2.3 可见性检测机制

复用 Orekit 的 ElevationDetector 事件检测器：
- 检测卫星仰角跨越地面站最低仰角阈值的事件
- maxCheck = 60.0秒（检测间隔）
- threshold = 0.1秒（事件定位精度）
- Handler 处理进入/离开事件，记录过境时间窗口

### 2.4 最大仰角计算

使用内部 StepHandler 类，在过境期间以固定步长（10秒）采样仰角，检测仰角峰值：
- 跟踪仰角变化趋势（递增/递减）
- 当仰角从递增转为递减时，记录当前值为最大仰角

---

## 3. 类设计

### 3.1 类结构

```java
package com.ht.cloud.utils;

@Data
@NoArgsConstructor
public class MeanOrbitStationVisibilityAnalysisUtil {
    // 状态变量
    private TopocentricFrame stationFrame;
    private Double preElevation;
    private List<StationVisibilityResult> stationVisibilityResults;
    private int count = 0;
    private boolean isPassing;

    /**
     * 基于平根轨道参数分析地面站可见性
     */
    public List<StationVisibilityResult> analysisStationByMeanOrbit(
        BAlnesMeanOrbit meanOrbit,
        BStation station,
        LocalDateTime startTime,
        LocalDateTime endTime
    );

    /**
     * 内部类：步长处理器，用于计算过境期间的最大仰角
     */
    private class StepHandler implements OrekitFixedStepHandler {
        protected boolean isPassedMaxElevation;

        @Override
        public void handleStep(final SpacecraftState s);
    }
}
```

### 3.2 核心方法实现逻辑

```
analysisStationByMeanOrbit(meanOrbit, station, startTime, endTime):

1. 初始化
   - 创建空的 stationVisibilityResults 列表
   - 转换时间：startTime/endTime → AbsoluteDate

2. 构建初始轨道
   - 从 meanOrbit 提取轨道参数（需乘1000转单位）
   - 创建 KeplerianOrbit（PositionAngleType.MEAN）
   - 参考系：TOD

3. 构建 DSSTPropagator
   - 创建 DormandPrince853Integrator
   - 创建 DSSTPropagator（PropagationType.MEAN）
   - 添加摄动力模型（Zonal, Tesseral, ThirdBody）
   - 设置初始状态

4. 构建地面站 TopocentricFrame
   - 创建 OneAxisEllipsoid（WGS84地球模型）
   - 创建 GeodeticPoint（经纬高）
   - 创建 TopocentricFrame

5. 配置 ElevationDetector
   - 设置最低仰角阈值
   - 添加 Handler（处理进入/离开事件）

6. 添加 StepHandler
   - 设置步长为10秒

7. 执行传播
   - propagator.propagate(startDate, endDate)

8. 返回结果
   - return stationVisibilityResults
```

---

## 4. 与参考类的对比

| 项目 | StationVisibilityAnalysisUtil（TLE） | MeanOrbitStationVisibilityAnalysisUtil（平根） |
|------|--------------------------------------|----------------------------------------------|
| 传播器 | TLEPropagator | DSSTPropagator |
| 输入 | BTle（两行数） | BAlnesMeanOrbit（平根参数） |
| 摄动力模型 | TLE内置（简化SGP4） | DSST完整模型（J2-J8、田谐、三体） |
| 参考系 | TEME（TLE默认） | TOD |
| 精度 | 一般（适合短弧） | 高（适合长弧预报） |
| 计算速度 | 快 | 较慢（需积分） |

---

## 5. 依赖关系

### 5.1 外部依赖

- Orekit 库（已在项目中使用）
  - DSSTPropagator, DSSTZonal, DSSTTesseral, DSSTThirdBody
  - ElevationDetector, TopocentricFrame
  - KeplerianOrbit, FramesFactory

- Hipparchus 库
  - DormandPrince853Integrator

### 5.2 内部依赖

- `BAlnesMeanOrbit` - 平根轨道参数实体
- `BStation` - 地面站实体
- `StationVisibilityResult` - 可见性分析结果BO
- `AbsoluteDateUtil` - 时间转换工具

---

## 6. 文件位置

**类文件**: `space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/utils/MeanOrbitStationVisibilityAnalysisUtil.java`

---

## 7. 实现约束

1. **单位转换**：BAlnesMeanOrbit 中的 semiMajorAxis 单位为 km，需乘 1000 转为 m
2. **角度转换**：倾角、RAAN、近地点幅角、平近点角单位为 deg，需转为 rad
3. **时间处理**：使用 AbsoluteDateUtil.utc8ToAbsoluteDate 转换 UTC+8 时间
4. **空值处理**：station.getMinElevation() 可能为空，需设置默认值（如 5.0 度）

---

## 8. 测试建议

1. 单元测试：使用已知轨道和地面站参数，验证可见性窗口计算结果
2. 对比测试：与 TLE 方法的计算结果进行对比（若同时有 TLE 和平根数据）
3. 边界测试：测试无过境、单次过境、多次过境场景
4. 精度测试：验证最大仰角计算的准确性

---

## 9. 后续扩展

可选的未来扩展方向：
- 支持批量地面站分析
- 支持多卫星分析
- 添加轨道误差传播分析
- 支持不同参考系的输入