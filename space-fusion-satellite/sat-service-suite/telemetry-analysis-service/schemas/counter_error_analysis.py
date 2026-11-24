"""
错误计数类参数分析结果模型
用于封装错误计数类参数的推荐算法及基准值信息
"""

from typing import Optional
from sqlmodel import SQLModel
from schemas.param_type_enum import ParamTypeEnum


class CounterErrorAnalysis(SQLModel):
    """
    错误计数类参数分析结果

    当参数分类为 COUNTER_ERROR 时，基于参数特征推荐最适合的异常检测算法，
    并给出基准值（错误计数类参数正常情况下值应为 0，非零即为异常信号）。

    例如: 参数名称含"坏数据计数" → recommended_algorithm="zero-threshold", accurate_value=0
          参数名称含"错误次数"     → recommended_algorithm="zero-threshold", accurate_value=0
    """

    # 参数ID
    param_id: int

    # 参数代号
    para_code: Optional[str] = None

    # 参数名称
    para_name: Optional[str] = None

    # 参数分类类型
    param_type: ParamTypeEnum

    # 准确值（基准值），错误计数类正常值应为 0
    accurate_value: Optional[int] = 0

    # 推荐算法标识（如 zero-threshold）
    recommended_algorithm: str

    # 原始处理描述
    proc_desc: Optional[str] = None