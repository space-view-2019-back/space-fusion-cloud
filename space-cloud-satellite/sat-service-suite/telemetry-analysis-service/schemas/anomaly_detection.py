"""
智能异常检测相关的数据模型
"""
from typing import Optional
from sqlmodel import SQLModel
from utils.anomaly_detection_tools import AnomalyRange
from utils.smart_algorithm_selector import AlgorithmRecommendation


class SmartAnomalyDetectionResult(SQLModel):
    """
    智能异常检测结果模型，用于API响应
    """
    recommendation: AlgorithmRecommendation
    normal_range: Optional[AnomalyRange] = None 