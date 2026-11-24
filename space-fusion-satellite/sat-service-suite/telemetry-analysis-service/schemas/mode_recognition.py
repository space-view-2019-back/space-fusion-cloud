"""
BIC+HMM 卫星遥测参数模态识别结果模型
用于封装基于贝叶斯信息准则(BIC)与隐马尔可夫模型(HMM)的分析结果
"""

from typing import Dict, List, Optional

from sqlmodel import SQLModel


class ModeInfo(SQLModel):
    """
    单个模态的统计信息

    每个模态由高斯分布参数化（均值与方差），通过对样本点
    按所属隐藏状态分组后统计得到。

    模态编号 (mode_id) 按 mean 升序分配：1 表示"最低"工作模态，
    数值越大表示工作强度/温度/电压等越高，便于直观解读。
    """

    # 模态编号 (1-based)，按均值升序映射
    mode_id: int

    # 该模态观测值的均值
    mean: float

    # 该模态观测值的标准差
    std: float

    # 该模态的样本数
    count: int

    # 该模态观测值实际范围 [min, max]
    value_range: List[float]


class ModeRecognitionResult(SQLModel):
    """
    单个遥测参数的 BIC+HMM 模态识别结果

    通过遍历候选隐藏状态数 (k=2..6)，用 BIC 选择最优 k，
    训练高斯 HMM 并用 Viterbi 解码出每个数据点所属的模态。
    """

    # 参数ID
    param_id: int

    # 参数代号
    para_code: Optional[str] = None

    # 参数名称
    para_name: Optional[str] = None

    # BIC 选定的最优隐藏状态数（即最终识别的模态数）
    optimal_state_count: int

    # 候选状态数 -> BIC 得分，键为候选 k 值
    bic_scores: Dict[int, float]

    # 各模态统计信息列表（按 mode_id 升序）
    modes: List[ModeInfo]

    # 每个数据点对应的模态编号（与输入列表顺序对齐；None 表示该点被过滤）
    state_sequence: List[Optional[int]]

    # 与 state_sequence 对齐的星上时间字符串（ISO 格式）
    satellite_times: List[Optional[str]]