"""
健康状态类参数分析结果模型
用于封装从 proc_desc 中识别出的准确值及推荐算法
"""

from typing import Optional
from sqlmodel import SQLModel
from schemas.param_type_enum import ParamTypeEnum


class HealthStatusAnalysis(SQLModel):
    """
    健康状态类参数分析结果

    当参数分类为 STATUS_HEALTH 时，解析 proc_desc，
    从枚举值中识别代表"正常/健康"的状态作为准确值（默认基准值），
    并基于描述特征推荐最适合的异常检测算法标识。

    proc_desc 格式为带数字前缀的枚举值，如 "0-健康|1-不健康"，
    准确值保留完整格式（含数字前缀）。

    例如: proc_desc="0-健康|1-不健康" → accurate_value="0-健康"
          proc_desc="0-正常|1-异常|2-故障" → accurate_value="0-正常"
    """

    # 参数ID
    param_id: int

    # 参数代号
    para_code: Optional[str] = None

    # 参数名称
    para_name: Optional[str] = None

    # 参数分类类型
    param_type: ParamTypeEnum

    # 准确值（从枚举值中识别的正常/健康状态，作为异常检测的基准值）
    # 保留完整格式含数字前缀，如 "0-健康"、"0-正常"
    accurate_value: Optional[str] = None

    # 推荐算法标识（如 frequency-statistics）
    recommended_algorithm: str

    # 原始处理描述
    proc_desc: Optional[str] = None