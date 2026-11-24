# 多变量 BIC+HMM 卫星遥测参数模态识别 - 设计文档

**日期**: 2026-10-10
**作者**: assistant
**状态**: 已实现 (v3 主参数-参考参数版)

## 1. 背景

单变量 BIC+HMM 已能识别单个遥测参数的工作状态，但实际卫星参数往往存在强关联：
- 电压上升 + 电流上升 → "负载启动"模态
- 温度下降 + 加热器开启 → "温度调节"模态

**真实场景特点**：
- 主参数是关注的核心（通常是判断系统状态的依据）
- 参考参数是辅助判据（与主参数存在耦合关系）
- 主参数处于"正常状态"时，参考参数的取值范围是相对稳定的
- 当参考参数偏离该范围时，可判定为异常

但**预先定义哪些参数相关是困难的**：
- 工程领域知识往往只能给出大致的"候选范围"
- 参数间的真实关联必须在数据中自动发现

本功能采用"**主参数-参考参数 + 自动成对检测 + 联合识别**"策略：
1. 调用方传入主参数 ID 列表与参考参数 ID 列表
2. 服务端对每个候选参数训练单变量 HMM 解码状态序列
3. 计算每个 `(主参数, 参考参数)` 对的状态序列归一化互信息 (NMI)
4. 仅对 NMI 超过阈值的参数对执行多变量 BIC+HMM 联合识别
5. 返回每个主参数的"正常状态"与各参考参数在该状态下的数值正常范围

## 1.5 接口示例

### 请求示例

```http
POST /analysis-hub/mode/recognize-joint HTTP/1.1
Content-Type: application/json

{
  "param_data": [
    {
      "param_id": 101,
      "para_code": "BAT_VOLT",
      "para_name": "母线电压",
      "param_value": 27.85,
      "satellite_time": "2025-01-01T00:00:00"
    },
    {
      "param_id": 101,
      "para_code": "BAT_VOLT",
      "para_name": "母线电压",
      "param_value": 28.02,
      "satellite_time": "2025-01-01T00:00:01"
    },
    ...
    {
      "param_id": 201,
      "para_code": "BAT_CURR",
      "para_name": "母线电流",
      "param_value": 3.42,
      "satellite_time": "2025-01-01T00:00:00"
    },
    ...
  ],
  "primary_param_ids": [101],
  "reference_param_ids": [201, 202, 203]
}
```

### 响应示例（成功）

```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "101-201": {
    "pair_key": "101-201",
    "primary_param_id": 101,
    "reference_param_id": 201,
    "nmi_score": 0.65,
    "optimal_state_count": 3,
    "bic_scores": {
      "2": 1820.5,
      "3": 1756.3,
      "4": 1789.2,
      "5": 1845.7,
      "6": 1912.1
    },
    "joint_modes": [
      {
        "mode_id": 1,
        "total_count": 420,
        "param_contributions": [
          {
            "param_id": 101,
            "mode_id": 1,
            "mean": 26.85,
            "std": 0.21,
            "count": 420
          },
          {
            "param_id": 201,
            "mode_id": 1,
            "mean": 2.50,
            "std": 0.15,
            "count": 420
          }
        ]
      },
      {
        "mode_id": 2,
        "total_count": 560,
        "param_contributions": [
          {
            "param_id": 101,
            "mode_id": 2,
            "mean": 28.10,
            "std": 0.18,
            "count": 560
          },
          {
            "param_id": 201,
            "mode_id": 2,
            "mean": 4.85,
            "std": 0.22,
            "count": 560
          }
        ]
      },
      {
        "mode_id": 3,
        "total_count": 200,
        "param_contributions": [
          {
            "param_id": 101,
            "mode_id": 3,
            "mean": 29.45,
            "std": 0.30,
            "count": 200
          },
          {
            "param_id": 201,
            "mode_id": 3,
            "mean": 7.20,
            "std": 0.35,
            "count": 200
          }
        ]
      }
    ],
    "state_sequence": [2, 2, 2, 1, 1, 3, 3, ...],
    "satellite_times": [
      "2025-01-01T00:00:00",
      "2025-01-01T00:00:01",
      "2025-01-01T00:00:02",
      ...
    ],
    "aligned_sample_count": 1180,
    "normal_mode_summary": {
      "normal_mode_id": 2,
      "primary_param_id": 101,
      "primary_mean": 28.10,
      "primary_std": 0.18,
      "primary_value_range": [27.74, 28.46],
      "reference_value_ranges": {
        "201": [4.41, 5.29]
      }
    }
  },
  "101-202": {
    "pair_key": "101-202",
    "primary_param_id": 101,
    "reference_param_id": 202,
    "nmi_score": 0.42,
    "optimal_state_count": 2,
    "bic_scores": {...},
    "joint_modes": [...],
    "state_sequence": [...],
    "satellite_times": [...],
    "aligned_sample_count": 1180,
    "normal_mode_summary": {
      "normal_mode_id": 1,
      "primary_param_id": 101,
      "primary_mean": 28.20,
      "primary_std": 0.20,
      "primary_value_range": [27.80, 28.60],
      "reference_value_ranges": {
        "202": [12.30, 13.50]
      }
    }
  }
}
```

### 响应示例（部分参数对未通过 NMI 阈值）

```json
{
  "101-201": { /* 通过 NMI=0.65, 联合识别成功 */ }
  /* 101-202 因 NMI=0.18 未通过阈值, 不返回 */
  /* 101-203 因参考参数无有效数据, 不返回 */
}
```

### 字段语义说明

| 字段 | 含义 |
|---|---|
| `pair_key` | 参数对标识，格式 "min_id-max_id"，较小 ID 在前 |
| `primary_param_id` | 该候选对中的主参数 |
| `reference_param_id` | 该候选对中的参考参数 |
| `nmi_score` | 单变量 HMM 状态序列的归一化互信息，越高同步性越强 |
| `optimal_state_count` | BIC 评分最小的 k，对应联合最优模态数 |
| `bic_scores` | 候选 k → BIC 评分 |
| `joint_modes[].mode_id` | 1..k，按联合均值向量 L2 范数升序重映射 |
| `joint_modes[].total_count` | 该联合模态的样本数 |
| `joint_modes[].param_contributions` | 组内各参数在该模态下的 mean / std / count |
| `state_sequence` | 重采样网格上的联合状态序列 |
| `satellite_times` | 与 state_sequence 对应的星上时间戳 |
| `aligned_sample_count` | 重采样后实际样本数 |
| `normal_mode_summary.normal_mode_id` | total_count 最大的联合模态，即主参数的"正常状态" |
| `normal_mode_summary.primary_value_range` | 主参数在正常状态下的 [mean-2*std, mean+2*std] |
| `normal_mode_summary.reference_value_ranges` | 各参考参数在正常状态下的数值正常范围 |

### 典型场景解读

- **NMI = 0.65, normal_mode_id = 2, primary_value_range = [27.74, 28.46]**：
  主参数 101 与参考参数 201 存在显著的模态同步性；正常运行状态下主参数 101
  应稳定在 27.74 ~ 28.46V 区间，对应的参考参数 201 应在 4.41 ~ 5.29A 区间。
  当主参数 101 处于该模态但参考参数 201 偏离 4.41~5.29A，可判定为异常。

- **结果字典中只包含通过 NMI 阈值的参数对**：
  调用方应遍历返回字典所有 key，针对每个主参数汇总其参考参数的正常范围，
  形成"主参数正常时各参考参数的合理取值范围"表。

## 2. 范围

### 2.1 在范围内
- 多参数联合时间序列的 BIC+HMM 模态识别
- 对角协方差多维高斯发射概率
- 统一周期重采样（中位数周期 + 前向填充）
- 最小重采样周期保护（小于 1 秒则跳过该参数对）
- 基于单变量 HMM 状态序列的 NMI 自动检测
- 主参数正常状态 = total_count 最大的联合模态
- 数值正常范围 = mean ± 2·std

### 2.2 不在范围内
- 全协方差（参数间相关性）
- 严格时间戳交集对齐
- NMI 阈值与正常范围 sigma 倍数的运行时配置（当前为常量）

## 4. 数据契约

### 4.1 请求
```python
class JointModeRecognitionRequest(SQLModel):
    param_data: List[BParamData]
    primary_param_ids: List[int]       # 主参数 ID 列表 (大致范围)
    reference_param_ids: List[int]     # 参考参数 ID 列表 (大致范围)
```

### 4.2 响应
```python
class ParamContribution(SQLModel):
    param_id: int
    mode_id: int
    mean: float
    std: float
    count: int

class JointModeInfo(SQLModel):
    mode_id: int
    total_count: int
    param_contributions: List[ParamContribution]

class NormalModeSummary(SQLModel):
    normal_mode_id: int                              # 出现频率最高的联合模态
    primary_param_id: int
    primary_mean: float
    primary_std: float
    primary_value_range: List[float]                  # [mean - 2*std, mean + 2*std]
    reference_value_ranges: Dict[int, List[float]]    # {ref_param_id: [low, high]}

class JointModeRecognitionResult(SQLModel):
    pair_key: str                            # "min_id-max_id"
    primary_param_id: int
    reference_param_id: int
    nmi_score: float
    optimal_state_count: int
    bic_scores: Dict[int, float]
    joint_modes: List[JointModeInfo]
    state_sequence: List[int]
    satellite_times: List[str]
    aligned_sample_count: int
    normal_mode_summary: NormalModeSummary
```

完整 URL: `POST /analysis-hub/mode/recognize-joint`

## 5. 算法流程

### 5.1 候选参数归集与单变量 HMM 训练

1. 合并 `primary_param_ids ∪ reference_param_ids` 作为候选集
2. 从 `param_data` 中归集各候选参数的时间序列
3. 对每个候选参数调用 `BicHmmRecognizer.recognize()` 训练单变量 HMM
4. 失败的参数跳过

### 5.2 主-参考参数对 NMI 检测

对每个 `(primary, reference)` 组合（`primary != reference`）：
1. 计算状态序列的归一化互信息 `NMI`
2. 若 `NMI >= PAIR_NMI_THRESHOLD` (0.3)，进入联合识别
3. 跳过 `primary == reference` 的情况

### 5.3 联合 BIC+HMM 训练（对通过阈值的参数对）

#### 5.3.1 统一周期重采样
- 取两参数周期中位数作为 `unified_period`
- 若 `unified_period < 1` 秒 → 跳过
- 在统一网格上对每个参数前向填充
- 缺失点整条剔除

#### 5.3.2 构建观测矩阵
- 形状 `(N, 2)`
- N ≥ 20，否则跳过

#### 5.3.3 BIC 遍历
- k ∈ [2, 6]
- `GaussianHMM(covariance_type='diag', n_init=5, n_iter=100, tol=1e-4)`
- `p(k, D) = 2k² + 2kD - k - 1`
- `BIC(k) = -2·logL(k) + p(k)·ln(N)`

#### 5.3.4 Viterbi 解码与重映射
- 按各状态均值向量的 L2 范数升序重编号为 1..k

#### 5.3.5 联合模态统计
对每个 `(mode_id, param_id)`：
- 计算 mean / std / count

### 5.4 主参数正常状态摘要

从 `joint_modes` 中：
1. 选择 `total_count` 最大的非空联合模态作为**正常状态**
2. 在该模态中找到主参数的 `mean / std`，计算 `primary_value_range = [mean - 2*std, mean + 2*std]`
3. 同理计算参考参数的 `reference_value_ranges[ref_id]`

## 6. 错误处理

| 情况 | 处理 |
|---|---|
| 候选参数数 < 2 | 返回 `{}` |
| `primary == reference` | 跳过该对 |
| 任一参数无有效数据 | 跳过该参数对 |
| 单变量 HMM 训练失败 | 跳过该参数 |
| 重采样后样本 < 20 | 跳过该参数对 |
| 统一周期 < 1 秒 | 跳过该参数对 |
| 联合 HMM 全部 k 失败 | 兜底 k=3 重训 |
| 单参数对失败 | 不影响其他参数对 |
| 整体异常 | 返回 `{}`，HTTP 200 |

## 7. 依赖复用

- `hmmlearn.GaussianHMM`
- `numpy`, `sqlmodel`, `fastapi`
- `utils.bic_hmm_recognizer.BicHmmRecognizer` —— 单变量 HMM 训练

## 8. 验收标准

1. **接口契约**
   - `POST /analysis-hub/mode/recognize-joint` 接收 `JointModeRecognitionRequest`
   - 返回 `Dict[str, JointModeRecognitionResult]`，键为 `"min_id-max_id"`
   - 单变量 `/recognize` 不受影响

2. **自动检测正确性**
   - 主参数与同步变化的参考参数 → 通过 NMI 阈值
   - 主参数与独立参考参数 → 被过滤

3. **联合识别正确性**
   - 双模态联合识别准确
   - 各参数贡献统计与原始数据一致

4. **正常状态摘要**
   - `normal_mode_id` = `total_count` 最大的联合模态
   - `primary_value_range` = `[mean - 2*std, mean + 2*std]`
   - `reference_value_ranges` 同理

5. **鲁棒性**
   - 候选参数 0 或 1 个 → `{}`
   - 单对失败不影响其他对
   - 整体异常 → `{}`，HTTP 200