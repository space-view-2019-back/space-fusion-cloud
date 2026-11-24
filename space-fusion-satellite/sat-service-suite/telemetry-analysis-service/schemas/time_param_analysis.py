"""
时间类参数分析结果模型
用于封装时间类参数的推荐算法信息
"""

from typing import Optional
from sqlmodel import SQLModel
from schemas.param_type_enum import ParamTypeEnum


class TimeParamAnalysis(SQLModel):
    """
    时间类参数分析结果

    当参数分类为 TIME 时，基于参数特征推荐最适合的异常检测算法。
    时间类参数是连续时序数据（GPS时间、时钟周期等），
    异常表现为突变、跳变或停滞，推荐使用时序预测法检测。

    例如: "GPS秒值"    → recommended_algorithm="time-series-forecast"
          "时钟周期"    → recommended_algorithm="time-series-forecast"
    """

    # 参数ID
    param_id: int

    # 参数代号
    para_code: Optional[str] = None

    # 参数名称
    para_name: Optional[str] = None

    # 参数分类类型
    param_type: ParamTypeEnum

    # 准确值（基准值），时间类无固定基准值，设为 None
    accurate_value: Optional[str] = None

    # 推荐算法标识（如 time-series-forecast）
    recommended_algorithm: str

    # 原始处理描述
    proc_desc: Optional[str] = None