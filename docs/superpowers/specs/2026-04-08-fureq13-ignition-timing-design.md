# 单批次轨控点火时刻计算 (FUREQ13) 设计文档

## 概述

本文档描述了 FUREQ13 算法的 Java 实现设计，用于计算单批次轨控点火时刻。该算法综合考虑了轨道交点周期、地影规避约束、指令上注时机等因素，生成最优的轨控点火时序。

## 需求来源

参考文档：`space-fusion-satellite/md/111.md`

## 类结构设计

### 文件位置

```
space-fusion-satellite/sat-space-dynamics/src/main/java/com/ht/cloud/
├── utils/
│   └── OrbitControlIgnitionCalculator.java      # 主计算工具类
├── model/dto/formation/
│   ├── FUREQ13_InputDTO.java                    # 输入参数封装
│   ├── FUREQ13_IgnitionTimingDTO.java           # 单个点火弧段结果
│   └── FUREQ13_OrbitControlResultDTO.java       # 算法总体结果

space-fusion-satellite/sat-space-dynamics/src/test/java/com/ht/cloud/
└── OrbitControlIgnitionCalculatorTest.java      # 单元测试
```

### 类设计

#### OrbitControlIgnitionCalculator

主计算工具类，包含一个公开的静态计算方法和若干私有辅助方法。

**职责：**
- 执行 FUREQ13 算法的完整计算流程
- 集成 Orekit 进行地影计算
- 输出标准化的点火时序结果

#### FUREQ13_InputDTO

输入参数封装数据传输对象。详见"输入参数设计"章节。

#### FUREQ13_OrbitControlResultDTO

算法总体结果数据传输对象。

**字段：**

| 字段名 | 类型 | 单位 | 说明 |
|--------|------|------|------|
| `ignitionCount` | `int` | - | 批次内点火次数 N_p' |
| `plannedDeltaA` | `double` | m | 批次内预计变轨量 Δā_mp |
| `estimatedFuelConsumption` | `double` | g | 预估燃料消耗 ΔM_Sfuel |
| `nextPassExitTime` | `LocalDateTime` | BJT | 下批过境首圈出站时间 |
| `ignitionTimings` | `List<FUREQ13_IgnitionTimingDTO>` | - | 点火时序列表 |

#### FUREQ13_IgnitionTimingDTO

单个点火弧段结果数据传输对象。

**字段：**

| 字段名 | 类型 | 单位 | 说明 |
|--------|------|------|------|
| `ignitionIndex` | `int` | - | 批次内点火序号 i (1-based) |
| `thrusterStartTime` | `LocalDateTime` | s | 电推启动时刻 t_Msi |
| `ignitionStartTime` | `LocalDateTime` | s | 电推点火开始时刻 t_p0i |
| `ignitionEndTime` | `LocalDateTime` | s | 电推点火结束时刻 t_pfi |

## 输入参数设计

### 输入参数封装

创建输入参数封装类 `FUREQ13_InputDTO`，包含以下字段：

**复用现有结构：**

| 参数 | 类型 | 来源 | 说明 |
|------|------|------|------|
| `localOrbit` | `BAlnesMeanOrbit` | 已有DTO | 本星当前轨道平根（TOD） |
| `basicOrbit` | `BAlnesMeanOrbit` | 已有DTO | 基准星轨道平根 |
| `planConfig` | `OrbitControlPlanConfig` | 已有DTO | 轨控配置参数 |
| `deltaRAANRef` | `double` | 已有字段 | 相对升交点赤经偏置 (deg) |
| `deltaArgOfLatRef` | `double` | 已有字段 | 相对相位偏置 (deg) |
| `tle` | `TLE` | 已有类 | TLE数据（用于地影计算） |

**新增参数：**

| 参数 | 类型 | 单位 | 说明 | 对应文档 |
|------|------|------|------|----------|
| `epochTime` | `LocalDateTime` | BJT | 轨道初值历元时 Ept_0 | 表19-序号2 |
| `commandUploadTime` | `LocalDateTime` | BJT | 指令上注时机 t_CMD | 式43 |
| `exitTime` | `LocalDateTime` | BJT | 首圈出境时间 | 表19-序号9 |
| `maxIgnitionDurationSec` | `double` | s | 单次点火最大时长 maxT_p | 表19-序号5 |
| `maxIgnitionCount` | `int` | - | 连续轨控最多圈数 N_p | 表19-序号6 |
| `thrusterDelaySec` | `double` | s | 电推启动延时 Δt_fDelay | 表19-序号7 |
| `minRevFirstControl` | `int` | - | 首控最小圈号 minP | 表19-序号8 |
| `eclipseAllowedDurationSec` | `double` | s | 地影区最大点火时长 Δt_pmax | 表19-序号10 |
| `smaChangePerSec` | `double` | m/s | 每秒半长轴变化量 Δā_1s | 来自FUREQ8 |
| `fuelConsumptionPerSec` | `double` | g/s | 每秒燃料消耗量 ΔM_fuel1s | 来自FUREQ8 |
| `deltaAoc` | `double` | m | 本批次内计划升轨量 Δā_oc | 表19-序号11 |
| `aTODref` | `double` | m | 标称轨道半长轴 | 式46 |

## 核心算法流程

### 步骤 a：计算轨道交点周期 T_dTOD

**公式（式39）：**
```
T_dTOD = T_TOD * [1 - (3*J2*Re²) / (2*(1-e²)² * a_TOD²) * (3 - 2.5*sin²(i_TOD))]
```

**实现：** 复用 `SatelliteFormationUtil.calculateCorrectedTemperature()`

### 步骤 b：计算轨道纬度幅角变化率 λ̇_TOD

**公式（式40）：**
```
λ̇_TOD = 360 / T_dTOD  (deg/s)
```

### 步骤 c：计算轨道远地点纬度幅角 v0

**公式（式41）：**
```
v0 = mod(ω_TOD + 180°, 360°)
```

### 步骤 d：计算首次过站后首个远地点时刻相对量 Δt_a

**公式（式42）：**
```
if λ0 ≤ v0:
    Δt_a = (v0 - λ_TOD) / λ̇_TOD
else:
    Δt_a = (v0 + 360° - λ_TOD) / λ̇_TOD
```

其中 λ0 为当前纬度幅角。

### 步骤 e：考虑指令上注时机修正 Δt_a0

**公式（式43）：**
```
Δt_a0 = Δt_a + k * T_TOD
```

其中 k 的取值需满足约束条件：
```
(Δt_a0 + Ept_0 + t_out > t_CMD + Δt_p + T_p/2) AND (Δt_a0 + Ept_0 + t_arrive < t_CMD + T_TOD)
```

**变量说明：**
- `t_out`: 点火弧段开始时刻相对于Ept_0的偏移
- `t_arrive`: 点火弧段结束时刻相对于Ept_0的偏移
- `t_CMD`: 指令上注时机
- `Δt_p`: 电推启动延时
- `T_p`: 点火时长（即 maxT_p）

**实现逻辑：** 从 k=0 开始，检查约束条件是否满足；若不满足则 k=1，直到满足为止。k 最大为 1。

### 步骤 f：计算待控量 Δā_mp

**升轨阶段（式44）：**
```
Δā_mp = min(Δā_m, Δā_oc)
```

**相位精控阶段（式45）：**
```
k = -Δλ_err / (T_oc * √μ * (a_TODref^(-1.5) - a_TOD^(-1.5)))

Δā_mp =
    0,                 if (1+k) ≤ 0
    (1+k) * Δā_oc,     if 0 < (1+k) ≤ p
    p * Δā_oc,         if (1+k) > p
```

**修正（式46）：**
```
Δā_mp = min(a_TODref + Δā_b - a_TOD, Δā_mp)
```

### 步骤 g：计算待轨控圈数 N_p'

**公式（式47）：**
```
N_p' = floor(Δā_mp / (maxT_p * Δā_1s)) + 1
```

### 步骤 h：计算本批次首次理论轨控点火起止时刻

**公式（式48）：**
```
t_p01 = max(
    floor(Ept_0 + Δt_a0 - 0.5*maxT_p),
    floor(Ept_0 + Δt_a0 + (minP - 2)*T_TOD - 0.5*maxT_p)
)
t_pf1 = t_p01 + maxT_p
```

### 步骤 i：计算非首次轨控点火起止时刻

**公式（式49）：**
```
t_p0i = t_p01 + (i-1) * T_TOD
t_pfi = t_pf1 + (i-1) * T_TOD
```

其中 i = 2, 3, ..., N_p'

### 步骤 j：地影规避约束修正

**判别因子（式50）：**
```
Fact1 = 1 if ΔT_u > Δt_pmax, else 0
Fact2 = 1 if t_M0 < t_uf - Δt_pmax, else 0
Fact3 = 1 if t_Mf > t_u0 + Δt_pmax, else 0
```

**偏置量（式51）：**
```
Δt_p = Fact1 * Fact2 * Fact3 * (t_uf - Δt_pmax - t_M0)
```

**修正后时刻：**
```
t_Mp0i = t_M0 + Δt_p
t_Mpfi = t_Mf + Δt_p
t_Msi = t_Mp0i - Δt_fDelay
```

### 步骤 k：预估本批次燃料消耗

**公式（式53）：**
```
ΔM_Sfuel = ΔM_fuel1s * N_p' * T_ignition
```

**变量说明：**
- `ΔM_fuel1s`: 每秒燃料消耗量 (g/s)
- `N_p'`: 点火次数
- `T_ignition`: 实际点火时长（即 maxT_p，单位：s）

**注意：** 原文档式53中使用 `Δt_p` 表示实际点火时长，与式51中的偏置量同名但含义不同，此处使用 `T_ignition` 避免混淆。

## 地影计算集成

### 使用 Orekit 进行地影计算

调用 `OrekitUtil.calculateSatelliteEclipseCycles()` 方法获取地影周期数据。

**时间范围确定：**
- 开始时间：首个点火时刻 - 1个轨道周期
- 结束时间：最后一个点火时刻 + 1个轨道周期

**代码示例：**
```java
List<OrekitUtil.EclipseCycle> eclipses = OrekitUtil.calculateSatelliteEclipseCycles(
    tle,
    startDate.shiftedBy(-periodSec),
    endDate.shiftedBy(periodSec)
);
```

## 错误处理

| 异常情况 | 处理方式 |
|----------|----------|
| 输入参数为空 | 抛出 `InvalidParamException` |
| 轨道参数不合理（如半长轴为0） | 抛出 `InvalidParamException` |
| 地影计算失败 | 记录日志，返回无地影约束的结果 |
| 计算出的点火次数为0 | 返回空结果列表 |

## 测试策略

### 单元测试

1. **基础计算验证**
   - 轨道交点周期计算
   - 纬度幅角变化率计算
   - 远地点纬度幅角计算

2. **边界条件测试**
   - 零偏心率
   - 极轨道倾角
   - 无地影约束

3. **交叉验证**
   - 与 `SatelliteFormationUtil.calcAscWindow()` 结果对比
   - 验证时间约束一致性
   - 验证燃料消耗估算

### 测试数据

使用项目中的模拟卫星数据进行测试：
- 半长轴：约 7000 km
- 偏心率：约 0.001
- 倾角：约 55° 或 97°

## 依赖关系

| 依赖类 | 用途 |
|--------|------|
| `OrekitUtil` | Orekit初始化、地影计算 |
| `SatelliteFormationUtil` | 轨道周期计算、标称轨道计算 |
| `OrbitUtil` | 角度规范化、轨道常数 |
| `AbsoluteDateUtil` | 时间转换 |
| `BAlnesMeanOrbit` | 轨道平根数据 |
| `OrbitControlPlanConfig` | 轨控配置 |
| `TLE` | TLE数据 |

## 实现优先级

1. 创建DTO类（`FUREQ13_InputDTO`, `FUREQ13_IgnitionTimingDTO`, `FUREQ13_OrbitControlResultDTO`）
2. 实现核心计算方法框架
3. 实现各步骤计算逻辑
4. 集成地影计算
5. 编写单元测试
6. 交叉验证

## 风险与缓解

| 风险 | 缓解措施 |
|------|----------|
| 地影计算精度影响点火时刻 | 使用Orekit高精度模型，设置合理的阈值 |
| 边界条件导致计算异常 | 完善输入参数校验 |
| 公式理解偏差 | 与文档逐项对照，添加详细注释 |