"""
b_param 表模型
定义参数表的 SQLModel 模型，省略不需要的字段
"""

from typing import Optional
from datetime import datetime
from sqlmodel import SQLModel, Field
from enum import Enum


class ProcIdEnum(int, Enum):
    """
    处理方法枚举
    - value: 数据库中存储的ID
    - display_name: 用于显示和业务逻辑的中文名称
    - description: 规则的详细说明
    """
    display_name: str
    description: str

    def __new__(cls, value: int, display_name: str, description: str):
        obj = int.__new__(cls, value)
        obj._value_ = value
        obj.display_name = display_name
        obj.description = description
        return obj

    SIGNED_INTEGER = (67, "有符号整型", "数据首位是符号位，正数直接使用原值，负数需要对其二进制按位取反后加1，得到实际值。")
    DOUBLE_PRECISION_FLOAT = (68, "双精度浮点数", "原始数据直接转为双精度浮点数格式读取（如 64 位浮点数）。")
    UNSIGNED_CURVE_MAPPING = (69, "无符号整公式换算", "原始数据先按无符号整数读取，再查表/计算，再查表/计算，映射为实际物理量。")
    SINGLE_PRECISION_FLOAT = (70, "单精度浮点数", "原始数据直接转为浮点数格式读取（如 IEEE 754 格式）。")
    STATUS_CODE = (77, "状态码", "数据作为无符号整数使用，根据数值查找对应的文字描述（如状态码对应不同状态名）。")
    UNSIGNED_INTEGER = (82, "无符号整型", "直接将原始数据当作无符号整数读取，无需转换。")
    TEMPERATURE_FORMULA = (84, "温度公式换算", "数据先转为无符号整数，再通过专用温度计算公式，转换为实际温度值。")
    ASCII_DECODING = (87, "ASCII解码", "数据转为无符号整数后，再按照 ASCII 编码表转换为对应字符。")
    SIGNED_CURVE_MAPPING = (88, "有符号整公式换算", "先将数据按补码方式还原为有符号整数，再查表/计算，映射为实际物理量。")


class BParam(SQLModel, table=True):
    """
    遥测参数模型 - 对应数据库中的 b_param 表
    """
    __tablename__: str = "b_param"

    id: Optional[int] = Field(default=None, primary_key=True)
    para_code: Optional[str] = Field(default=None, description="参数代号")
    para_name: Optional[str] = Field(default=None, description="参数名称")
    para_len: Optional[int] = Field(default=None, description="字节长度")
    para_offset: Optional[int] = Field(default=None, description="字节偏移量")
    para_mask: Optional[str] = Field(default=None, description="参数掩码")
    proc_id: Optional[int] = Field(default=None, description="处理过程ID")
    proc_desc: Optional[str] = Field(default=None, description="处理过程描述")
    update_time: Optional[datetime] = Field(default=None, description="更新时间")
    para_unit: Optional[str] = Field(default=None, description="工程单位")
    satellite_id: Optional[int] = Field(default=None, description="卫星ID")
    pkg_id: Optional[int] = Field(default=None, description="所属包ID")
    sys_code: Optional[str] = Field(default=None, description="系统代号")


class BParamResponse(SQLModel):
    """参数查询响应模型"""
    
    id: int
    para_code: Optional[str] = None
    para_name: Optional[str] = None
    para_len: Optional[int] = None
    para_offset: Optional[int] = None
    para_mask: Optional[str] = None
    proc_id: Optional[int] = None
    proc_desc: Optional[str] = None
    update_time: Optional[int] = None
    para_unit: Optional[str] = None
    satellite_id: Optional[int] = None
    pkg_id: Optional[int] = None
    sys_code: Optional[str] = None


class BParamQuery(SQLModel):
    """参数查询条件模型"""
    
    para_code: Optional[str] = None
    para_name: Optional[str] = None
    satellite_id: Optional[int] = None
    pkg_id: Optional[int] = None
    sys_code: Optional[str] = None
    limit: int = Field(default=100, le=1000, description="查询限制数量")
    offset: int = Field(default=0, ge=0, description="查询偏移量") 