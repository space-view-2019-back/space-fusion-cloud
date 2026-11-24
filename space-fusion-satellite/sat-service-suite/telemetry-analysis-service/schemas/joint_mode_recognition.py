"""
多变量 BIC+HMM 卫星遥测参数模态识别结果模型

用于封装多个相关参数的联合模态识别结果,
联合模态由多维高斯发射概率建模, 通过 BIC 选取最优状态数。

设计要点:
  - 主参数 (primary): 调用方关注的核心参数
  - 参考参数 (reference): 与主参数存在模态关联的辅助参数
  - 服务端对每个 (主参数, 参考参数) 对自动检测同步性, 仅对通过的对做联合识别
  - 返回结果包含"主参数的正常状态"与各参考参数在该状态下的数值正常范围
"""

from typing import Dict, List

from sqlmodel import SQLModel

from schemas.b_param_data import BParamData


class JointModeRecognitionRequest(SQLModel):
    """
    联合模态识别请求体

    调用方传入:
      1. 混合的遥测数据列表 (param_data) —— 与单变量端点入参完全一致
      2. 主参数 ID 列表 (primary_param_ids) —— 调用方关注的核心参数
      3. 参考参数 ID 列表 (reference_param_ids) —— 与主参数相关联的辅助参数

    服务端会对每个 (primary, reference) 组合 (primary != reference):
      - 分别训练单变量 HMM, 计算状态序列的归一化互信息 (NMI)
      - 仅对 NMI >= 阈值的参数对执行多变量 BIC+HMM 联合识别
    """

    # 原始遥测数据列表 (与单变量端点入参一致)
    param_data: List[BParamData]

    # 主参数 ID 列表 (大致范围, 服务端会自动检测其中真正存在模态关系的参数对)
    primary_param_ids: List[int]

    # 参考参数 ID 列表 (大致范围, 服务端会自动检测其中真正存在模态关系的参数对)
    reference_param_ids: List[int]


class ParamContribution(SQLModel):
    """
    单个参数在某个联合模态下的贡献统计
    """

    # 参数 ID
    param_id: int

    # 联合模态编号
    mode_id: int

    # 该参数在该联合模态下的样本均值
    mean: float

    # 该参数在该联合模态下的样本标准差
    std: float

    # 该参数在该联合模态下的样本数
    count: int


class JointModeInfo(SQLModel):
    """
    单个联合模态的统计信息

    mode_id 按联合均值向量 L2 范数升序排列, 1 表示"低活动"模态。
    """

    # 联合模态编号 (1-based)
    mode_id: int

    # 该联合模态的样本总数
    total_count: int

    # 组内各参数在该联合模态下的贡献统计
    param_contributions: List[ParamContribution]


class NormalModeSummary(SQLModel):
    """
    主参数的正常状态摘要

    用于跨参数异常检测: 当主参数处于"正常状态"时, 各参考参数的数值正常范围。
    "正常状态"取出现频率最高的联合模态 (total_count 最大的 mode_id);
    "数值正常范围"采用 mean ± 2*std。
    """

    # 正常联合模态 ID (出现频率最高者)
    normal_mode_id: int

    # 主参数在该模式下的统计
    primary_param_id: int
    primary_mean: float
    primary_std: float
    primary_value_range: List[float]              # [low, high] = [mean - 2*std, mean + 2*std]

    # 各参考参数在该模式下的数值正常范围: {ref_param_id: [low, high]}
    reference_value_ranges: Dict[int, List[float]]


class PairStateSyncScore(SQLModel):
    """
    参数对的状态同步性度量

    保留 schema 以备未来扩展 (例如日志中记录所有对的 NMI 与是否通过阈值)。
    字段命名与请求体的 primary/reference 一致。
    """

    primary_param_id: int
    reference_param_id: int
    nmi_score: float
    is_related: bool


class JointModeRecognitionResult(SQLModel):
    """
    单个 (主参数, 参考参数) 对的联合模态识别结果
    """

    # 参数对标识 (格式: "min_id-max_id", 较小 ID 在前)
    pair_key: str

    # 该对中的主参数 ID
    primary_param_id: int

    # 该对中的参考参数 ID
    reference_param_id: int

    # 状态同步度 (NMI)
    nmi_score: float

    # BIC 选定的最优隐藏状态数
    optimal_state_count: int

    # 候选状态数 -> BIC 得分
    bic_scores: Dict[int, float]

    # 联合模态信息列表 (按 mode_id 升序)
    joint_modes: List[JointModeInfo]

    # 与重采样时间网格对齐的联合状态序列
    state_sequence: List[int]

    # 重采样后的星上时间戳 (ISO 字符串)
    satellite_times: List[str]

    # 重采样后实际参与建模的样本数
    aligned_sample_count: int

    # 主参数正常状态摘要 (含各参考参数数值正常范围)
    normal_mode_summary: NormalModeSummary