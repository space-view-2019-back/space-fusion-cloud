# BIC+HMM 卫星遥测参数模态识别 - 设计文档

**日期**: 2026-10-10
**作者**: assistant
**状态**: 待审阅

## 1. 背景与目标

卫星遥测参数（如电压、温度、电流、姿态角等）在长期运行中通常呈现出多种典型工作
模态（开机、待机、工作、关机等）。自动识别这些模态，对于：

- 异常检测（不同模态对应不同正常值范围）
- 趋势预测（按模态分别建模）
- 故障诊断（识别偏离正常模态的异常状态）

都具有重要意义。

本功能基于 **BIC（贝叶斯信息准则）+ HMM（隐马尔可夫模型）** 实现：
- HMM 用高斯发射概率建模连续遥测参数
- BIC 自动从候选状态数中选取最优模态数，避免人工设定
- Viterbi 解码得到每个数据点所属模态

## 1.5 接口示例

### 请求示例

```http
POST /analysis-hub/mode/recognize HTTP/1.1
Content-Type: application/json

[
  {
    "param_id": 101,
    "para_code": "BAT_VOLT",
    "para_name": "母线电压",
    "param_value": 27.85,
    "satellite_time": "2025-01-01T00:00:00",
    "satellite_id": 1
  },
  {
    "param_id": 101,
    "para_code": "BAT_VOLT",
    "para_name": "母线电压",
    "param_value": 28.02,
    "satellite_time": "2025-01-01T00:00:01",
    "satellite_id": 1
  },
  ...
  {
    "param_id": 102,
    "para_code": "BUS_CURR",
    "para_name": "母线电流",
    "param_value": 3.42,
    "satellite_time": "2025-01-01T00:00:00",
    "satellite_id": 1
  },
  ...
]
```

### 响应示例

```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "101": {
    "param_id": 101,
    "para_code": "BAT_VOLT",
    "para_name": "母线电压",
    "optimal_state_count": 3,
    "bic_scores": {
      "2": 412.5,
      "3": 388.2,
      "4": 396.7,
      "5": 410.1,
      "6": 425.8
    },
    "modes": [
      {
        "mode_id": 1,
        "mean": 26.85,
        "std": 0.21,
        "count": 420,
        "value_range": [26.40, 27.35]
      },
      {
        "mode_id": 2,
        "mean": 28.10,
        "std": 0.18,
        "count": 380,
        "value_range": [27.70, 28.50]
      },
      {
        "mode_id": 3,
        "mean": 29.45,
        "std": 0.30,
        "count": 200,
        "value_range": [28.90, 30.10]
      }
    ],
    "state_sequence": [2, 2, 1, 1, 1, 3, 3, ...],
    "satellite_times": [
      "2025-01-01T00:00:00",
      "2025-01-01T00:00:01",
      "2025-01-01T00:00:02",
      ...
    ]
  },
  "102": {
    "param_id": 102,
    "para_code": "BUS_CURR",
    "para_name": "母线电流",
    "optimal_state_count": 2,
    "bic_scores": {
      "2": 256.4,
      "3": 268.9,
      "4": 280.1,
      "5": 295.7,
      "6": 312.3
    },
    "modes": [
      {
        "mode_id": 1,
        "mean": 2.85,
        "std": 0.12,
        "count": 560,
        "value_range": [2.50, 3.20]
      },
      {
        "mode_id": 2,
        "mean": 5.42,
        "std": 0.25,
        "count": 440,
        "value_range": [4.90, 6.00]
      }
    ],
    "state_sequence": [1, 1, 2, 2, 1, 1, 2, ...],
    "satellite_times": [
      "2025-01-01T00:00:00",
      "2025-01-01T00:00:01",
      ...
    ]
  }
}
```

### 字段语义说明

| 字段 | 含义 |
|---|---|
| `optimal_state_count` | BIC 评分最小的候选 k，对应该参数的最优模态数 |
| `bic_scores` | 候选 k → BIC 评分，键为候选状态数（字符串形式），便于 JSON 序列化 |
| `modes[].mode_id` | 1..k，按 mean 升序重映射后的模态编号 |
| `modes[].mean / std` | 该模态下样本的均值与标准差 |
| `modes[].count` | 该模态下样本数 |
| `modes[].value_range` | 该模态下样本的 `[min, max]` 实际取值范围 |
| `state_sequence` | 与输入数据点顺序对齐的模态编号（None 表示该点被过滤） |
| `satellite_times` | 与 `state_sequence` 一一对应的星上时间戳 |

### 典型场景解读

- **最优模态数 = 3，模态 2 样本最多**：该参数存在 3 个典型工作状态，且"模态 2"出现频率最高
- **BIC 评分序列单调**：BIC 在最优 k 处明显下降后回升，说明最优解是显著的
- **state_sequence 局部聚簇**：连续相同的模态编号代表参数在该时段处于稳定工作状态

## 2. 范围

### 2.1 在范围内
- 一维连续遥测参数（如电压、电流、温度等数值型时间序列）
- 输入数据格式：`List[BParamData]`（与现有 `anomaly_detection/analyze` 完全一致）
- 自动判定每个参数的最优模态数（候选范围 2~6）
- 输出每个参数的模态序列与各模态统计信息

### 2.2 不在范围内
- 多维联合模态识别（仅做单变量）
- 离散/枚举型参数的状态识别（这些属于 `health_status` 频率统计范畴）
- 回传到 Java 后端（明确仅返回给调用方）
- 在线/增量识别（仅离线批量）

## 3. 架构

复用现有的 `routers / utils / schemas` 三层结构，与 `anomaly_detection` 完全平行：

```
FastAPI 入口 (main.py)
        │
        ├─ routers/mode_recognition.py  ← 新增 (HTTP 层)
        │
        └─ utils/bic_hmm_recognizer.py  ← 新增 (核心算法)
                │
                └─ schemas/mode_recognition.py  ← 新增 (数据契约)
```

### 3.1 路由设计
- **文件**: `routers/mode_recognition.py`
- **前缀**: `/mode`
- **标签**: `["模态识别"]`
- **端点**: `POST /mode/recognize`
- **入参**: `List[BParamData]`（与 `/anomaly/analyze` 一致）
- **出参**: `Dict[int, ModeRecognitionResult]`，键为 `param_id`
- **错误处理**: 路由层不抛业务异常；个别参数失败时返回空字典对应键或跳过；整体不抛 5xx

### 3.2 数据契约
新增 `schemas/mode_recognition.py`：

```python
class ModeInfo(SQLModel):
    mode_id: int                  # 1-based 模态编号（按均值升序映射）
    mean: float                   # 该模态观测值均值
    std: float                    # 该模态观测值标准差
    count: int                    # 该模态样本数
    value_range: List[float]      # [min, max]，实际样本范围


class ModeRecognitionResult(SQLModel):
    param_id: int
    para_code: Optional[str] = None
    para_name: Optional[str] = None
    optimal_state_count: int                          # BIC 选出的最优状态数
    bic_scores: Dict[int, float]                    # 候选状态数 → BIC 得分
    modes: List[ModeInfo]                           # 按 mode_id 升序
    state_sequence: List[int]                       # 与输入对齐的模态编号序列
    satellite_times: List[Optional[str]]             # 对应的星上时间字符串
```

### 3.3 算法实现
新增 `utils/bic_hmm_recognizer.py`，核心类 `BicHmmRecognizer`：

**算法流程**（对每个参数独立执行）：

1. **数据预处理**
   - 按 `satellite_time` 升序排序（空时回退 `1970-01-01`）
   - 提取 `param_value`，构成 `numpy.ndarray[float]`，形状 `(N, 1)`
   - 过滤 `None`，要求 `N >= 20`，否则跳过

2. **候选状态数遍历**（k = 2, 3, 4, 5, 6）
   - 多随机初始化（`n_init=5`）训练 GaussianHMM（`covariance_type="diag"`）
   - 取最优 `logL`（似然对数）
   - 训练失败（似然非有限）跳过该 k
   - 计算 BIC：`BIC(k) = -2·logL(k) + p(k)·ln(N)`
     - 自由参数数：`p(k) = k·(k-1)` 转移 + `k·2` 均值/方差 + `(k-1)` 初始分布 = `2k² - 1`

3. **选择最优 k**
   - 取 `BIC` 最小者；若全部失败则取默认 `k=3`

4. **重训 + 解码**
   - 用最优 k 重训 HMM（同样 `n_init=5`）
   - `model.predict(X)` 得到状态序列
   - 按各状态均值升序重映射成 1..k（保证 `mode_id` 直观稳定）

5. **统计每个模态**
   - `mean / std / count / value_range`
   - 写入 `ModeInfo` 列表

### 3.4 注册到主应用
- 更新 `schemas/__init__.py`：导出新模型
- 更新 `main.py`：包含新路由，prefix 与现有保持一致 `/analysis-hub`
- 完整 URL：`/analysis-hub/mode/recognize`

## 4. 依赖变更

`pyproject.toml` 新增：

```toml
"hmmlearn>=0.3.3",
```

理由：
- 项目已使用 `scipy / numpy / scikit-learn 生态`，`hmmlearn` 依赖与之天然契合
- `hmmlearn` 是 Python HMM 事实标准，提供 Baum-Welch / Viterbi / 多初始化等成熟 API
- 手写实现会显著增加代码量与维护成本

## 5. 错误与边界处理

| 情况 | 处理 |
|------|------|
| `param_value` 全部为 None | 跳过该参数，不返回结果 |
| 数据点 < 20 | 跳过该参数，记录 warn 日志 |
| HMM 训练失败（似然非有限） | 跳过该 k，从其他 k 中选最优；若全部失败则 `optimal_state_count=3`，模态信息空 |
| `param_id` 为 None | 跳过该数据点 |
| 整批参数全部失败 | 返回 `{}`，HTTP 200 |
| 单参数异常不影响其他参数 | `try/except` 包裹，吞异常并打日志 |

## 6. 验收标准

1. **功能正确性**
   - 对人工构造的明显双模态数据（如 `[-1, -1, 1, 1, -1, 1]`），能正确识别为 2 个模态
   - 单峰高斯分布数据应识别为 2 模态（最小候选数）
   - 多峰数据应识别出与峰数一致的模态数

2. **接口契约**
   - `POST /analysis-hub/mode/recognize` 接受 `List[BParamData]`
   - 返回 `Dict[int, ModeRecognitionResult]`，键为 `param_id`
   - 入参格式与 `anomaly_detection/analyze` 完全一致

3. **鲁棒性**
   - 空列表 → `{}`
   - 全 None 数据 → `{}`
   - 单个坏数据不影响其他参数

4. **可观测性**
   - 各阶段（数据筛选 / BIC 计算 / 模态选择 / Viterbi 解码）均有日志
   - 失败原因可追溯

## 7. 后续可能扩展（不在本次实现范围内）

- 多变量 HMM（同时考虑多个相关参数）
- GMM-HMM（发射概率用混合高斯）
- 在线/增量识别
- 模态转移异常检测
- 回传给 Java 后端存储