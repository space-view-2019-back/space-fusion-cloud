"""
参数类型枚举
定义参数分类的枚举值，供 schemas 层模型与 utils 层分类器共用
"""

from enum import Enum


class ParamTypeEnum(str, Enum):
    """参数类型枚举"""
    NUMERIC = "数值类"
    STATUS_BINARY = "状态类（二元状态）"
    STATUS_MULTI = "状态类（多元状态）"
    STATUS_HEALTH = "状态类（健康状态）"
    STATUS_NO_DESC = "状态类（无描述状态）"
    MEMORY = "内存类"
    TIME = "时间类"
    COUNTER_NORMAL = "计数类（常规计数）"
    COUNTER_ERROR = "计数类（错误计数）"
    SYSTEM = "系统类"
    USELESS = "无用类"