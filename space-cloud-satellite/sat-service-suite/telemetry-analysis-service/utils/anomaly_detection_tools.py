"""
通用异常检测工具类
提供3σ、IQR、MAD等多种异常检测算法的统一接口
"""

import logging
from abc import ABC, abstractmethod
from dataclasses import dataclass
from enum import Enum
from typing import List, Optional, Tuple

import numpy as np


class AnomalyDetectionAlgorithmEnum(str, Enum):
    """异常检测算法枚举"""
    THREE_SIGMA = "3-sigma"
    IQR = "iqr"
    MAD = "mad"

    def __str__(self):
        """确保枚举成员在用作字符串时返回其值。"""
        return self.value


@dataclass
class AnomalyResult:
    """异常检测结果"""
    is_anomaly: bool  # 是否异常
    anomaly_score: float  # 异常分数 (0-1)
    algorithm_name: AnomalyDetectionAlgorithmEnum  # 使用的算法名称
    additional_info: dict  # 算法特定的附加信息


@dataclass
class AnomalyRange:
    """异常检测的正常值范围"""
    lower_bound: float  # 下界
    upper_bound: float  # 上界
    algorithm_name: AnomalyDetectionAlgorithmEnum  # 算法名称
    data_points_count: int  # 数据点数量
    additional_info: dict  # 算法特定的附加信息


class BaseAnomalyDetector(ABC):
    """异常检测器基类"""

    def __init__(self, name: AnomalyDetectionAlgorithmEnum):
        self.name = name
        self.logger = logging.getLogger(f"AnomalyDetector.{name.value}")

    @abstractmethod
    def detect_anomalies(self, data: np.ndarray) -> List[AnomalyResult]:
        """
        检测异常值
        
        Args:
            data: 数值数据NumPy数组
            
        Returns:
            异常检测结果列表
        """
        pass

    @abstractmethod
    def get_normal_range(self, data: np.ndarray) -> Optional['AnomalyRange']:
        """
        获取正常值范围
        
        Args:
            data: 数值数据NumPy数组
            
        Returns:
            正常值范围
        """
        pass

    @abstractmethod
    def get_minimum_data_points(self) -> int:
        """获取最少数据点数量"""
        pass


class ThreeSigmaDetector(BaseAnomalyDetector):
    """
    3-Sigma异常检测器
    
    适用于：
    - 近似正态分布的数据
    - 稳定的时间序列数据
    - 需要快速统计分析的场景
    
    原理：
    - 基于正态分布假设，99.7%的数据应在μ±3σ范围内
    - 超出此范围的数据被认为是异常值
    """

    def __init__(self, sigma_multiplier: float = 3.0):
        """
        初始化3-Sigma检测器
        
        Args:
            sigma_multiplier: σ倍数，默认3.0
        """
        super().__init__(AnomalyDetectionAlgorithmEnum.THREE_SIGMA)
        self.sigma_multiplier = sigma_multiplier

    def calculate_sigma_stats(self, data: np.ndarray) -> Tuple[float, float, float, float]:
        """计算均值、标准差和边界"""
        mean = np.mean(data)
        std_dev = np.std(data, ddof=1)
        lower_bound = mean - self.sigma_multiplier * std_dev
        upper_bound = mean + self.sigma_multiplier * std_dev
        return float(mean), float(std_dev), float(lower_bound), float(upper_bound)

    def detect_anomalies(self, data: np.ndarray) -> List[AnomalyResult]:
        """检测异常值"""
        if len(data) < self.get_minimum_data_points():
            return []

        mean, std_dev, lower_bound, upper_bound = self.calculate_sigma_stats(data)

        results = []
        for i, value in enumerate(data):
            is_anomaly = value < lower_bound or value > upper_bound

            # 计算Z分数
            z_score = (value - mean) / std_dev if std_dev > 0 else 0

            # 使用三元表达式计算异常分数
            anomaly_score = min(1.0, abs(z_score) / self.sigma_multiplier) if is_anomaly else 0.0

            results.append(AnomalyResult(
                is_anomaly=is_anomaly,
                anomaly_score=anomaly_score,
                algorithm_name=self.name,
                additional_info={
                    'z_score': z_score,
                    'distance_from_mean': abs(value - mean),
                    'mean': mean,
                    'std_dev': std_dev
                }
            ))

        return results

    def get_normal_range(self, data: np.ndarray) -> Optional[AnomalyRange]:
        """获取正常值范围"""
        if len(data) < self.get_minimum_data_points():
            return None

        mean, std_dev, lower_bound, upper_bound = self.calculate_sigma_stats(data)

        return AnomalyRange(
            lower_bound=lower_bound,
            upper_bound=upper_bound,
            algorithm_name=self.name,
            data_points_count=len(data),
            additional_info={
                'mean': mean,
                'std_dev': std_dev,
                'sigma_multiplier': self.sigma_multiplier
            }
        )

    def get_minimum_data_points(self) -> int:
        """获取最少数据点数量"""
        return 10  # 3-Sigma需要至少10个数据点来计算有意义的统计信息


class IQRDetector(BaseAnomalyDetector):
    """
    IQR (Interquartile Range) 异常检测器
    
    适用于：
    - 任何分布的数据
    - 对异常值鲁棒的场景
    - 箱线图异常检测
    
    原理：
    - 基于四分位数，使用Q1-1.5*IQR和Q3+1.5*IQR作为异常值界限
    - 对异常值不敏感，适合各种分布
    """

    def __init__(self, multiplier: float = 1.5):
        """
        初始化IQR检测器
        
        Args:
            multiplier: IQR倍数，默认1.5
        """
        super().__init__(AnomalyDetectionAlgorithmEnum.IQR)
        self.multiplier = multiplier

    def calculate_iqr_stats(self, data: np.ndarray) -> Tuple[float, float, float, float, float]:
        """计算IQR统计数据和边界"""
        q1 = np.percentile(data, 25)
        q3 = np.percentile(data, 75)
        iqr = q3 - q1
        lower_bound = q1 - self.multiplier * iqr
        upper_bound = q3 + self.multiplier * iqr
        return float(q1), float(q3), float(iqr), float(lower_bound), float(upper_bound)

    def detect_anomalies(self, data: np.ndarray) -> List[AnomalyResult]:
        """检测异常值"""
        if len(data) < self.get_minimum_data_points():
            return []

        q1, q3, iqr, lower_bound, upper_bound = self.calculate_iqr_stats(data)

        results = []
        for value in data:
            is_anomaly = value < lower_bound or value > upper_bound

            # 计算异常分数
            if is_anomaly:
                if value < lower_bound:
                    anomaly_score = min(1.0, (lower_bound - value) / (iqr if iqr > 0 else 1))
                else:
                    anomaly_score = min(1.0, (value - upper_bound) / (iqr if iqr > 0 else 1))
            else:
                anomaly_score = 0.0

            results.append(AnomalyResult(
                is_anomaly=is_anomaly,
                anomaly_score=anomaly_score,
                algorithm_name=self.name,
                additional_info={
                    'q1': q1,
                    'q3': q3,
                    'iqr': iqr,
                    'distance_from_q1': abs(value - q1),
                    'distance_from_q3': abs(value - q3)
                }
            ))

        return results

    def get_normal_range(self, data: np.ndarray) -> Optional[AnomalyRange]:
        """获取正常值范围"""
        if len(data) < self.get_minimum_data_points():
            return None

        q1, q3, iqr, lower_bound, upper_bound = self.calculate_iqr_stats(data)

        return AnomalyRange(
            lower_bound=lower_bound,
            upper_bound=upper_bound,
            algorithm_name=self.name,
            data_points_count=len(data),
            additional_info={
                'q1': q1,
                'q3': q3,
                'iqr': iqr,
                'multiplier': self.multiplier
            }
        )

    def get_minimum_data_points(self) -> int:
        """获取最少数据点数量"""
        return 5  # IQR需要至少5个数据点来计算四分位数


class MADDetector(BaseAnomalyDetector):
    """
    MAD (Median Absolute Deviation) 异常检测器
    
    适用于：
    - 非正态分布数据
    - 对异常值鲁棒的场景
    - 需要快速异常检测的场景
    
    原理：
    - 基于中位数绝对偏差，对异常值高度鲁棒
    - 使用中位数和MAD值定义正常范围
    """

    def __init__(self, threshold_multiplier: float = 3.5):
        """
        初始化MAD检测器
        
        Args:
            threshold_multiplier: MAD阈值倍数，默认3.5
        """
        super().__init__(AnomalyDetectionAlgorithmEnum.MAD)
        self.threshold_multiplier = threshold_multiplier

    def calculate_mad_stats(self, data: np.ndarray) -> Tuple[float, float]:
        """计算中位数和MAD"""
        median = np.median(data)
        mad = np.median(np.abs(data - median))
        return float(median), float(mad)

    def detect_anomalies(self, data: np.ndarray) -> List[AnomalyResult]:
        """检测异常值"""
        if len(data) < self.get_minimum_data_points():
            return []

        median, mad = self.calculate_mad_stats(data)

        # 处理MAD为0的情况
        if mad == 0:
            # MAD=0表示数据过于集中，MAD算法不适用
            # 这种情况应该由智能选择器自动切换到IQR算法
            # 如果仍然使用MAD算法，返回所有正常值
            return [AnomalyResult(
                is_anomaly=False,
                anomaly_score=0.0,
                algorithm_name=self.name,
                additional_info={
                    'median': float(median),
                    'mad': float(mad),
                    'distance_from_median': float(abs(value - median)),
                    'note': 'MAD=0，数据过于集中，建议使用IQR算法'
                }
            ) for value in data]

        # 计算上下界
        lower_bound = median - self.threshold_multiplier * mad
        upper_bound = median + self.threshold_multiplier * mad

        results = []
        for value in data:
            is_anomaly = value < lower_bound or value > upper_bound

            # 计算异常分数
            if is_anomaly:
                distance_from_bound = min(abs(value - lower_bound), abs(value - upper_bound))
                anomaly_score = min(1.0, distance_from_bound / (mad * self.threshold_multiplier))
            else:
                anomaly_score = 0.0

            results.append(AnomalyResult(
                is_anomaly=is_anomaly,
                anomaly_score=anomaly_score,
                algorithm_name=self.name,
                additional_info={
                    'median': median,
                    'mad': mad,
                    'distance_from_median': abs(value - median)
                }
            ))

        return results

    def get_normal_range(self, data: np.ndarray) -> Optional[AnomalyRange]:
        """获取正常值范围"""
        if len(data) < self.get_minimum_data_points():
            return None

        median, mad = self.calculate_mad_stats(data)

        # 处理MAD为0的情况
        if mad == 0:
            # 所有值都等于中位数，区间就是这个值
            return AnomalyRange(
                lower_bound=float(median),
                upper_bound=float(median),
                algorithm_name=self.name,
                data_points_count=len(data),
                additional_info={
                    'median': float(median),
                    'mad': float(mad),
                    'threshold_multiplier': self.threshold_multiplier
                }
            )

        lower_bound = median - self.threshold_multiplier * mad
        upper_bound = median + self.threshold_multiplier * mad

        return AnomalyRange(
            lower_bound=lower_bound,
            upper_bound=upper_bound,
            algorithm_name=self.name,
            data_points_count=len(data),
            additional_info={
                'median': median,
                'mad': mad,
                'threshold_multiplier': self.threshold_multiplier
            }
        )

    def get_minimum_data_points(self) -> int:
        """获取最少数据点数量"""
        return 5  # MAD需要至少5个数据点来计算中位数


class AnomalyDetectionToolkit:
    """
    异常检测工具包
    提供统一的接口来使用不同的异常检测算法
    """

    def __init__(self):
        self.detectors = {
            AnomalyDetectionAlgorithmEnum.THREE_SIGMA: ThreeSigmaDetector(),
            AnomalyDetectionAlgorithmEnum.IQR: IQRDetector(),
            AnomalyDetectionAlgorithmEnum.MAD: MADDetector()
        }
        self.logger = logging.getLogger("AnomalyDetectionToolkit")

    def get_detector(self, algorithm_name: AnomalyDetectionAlgorithmEnum) -> Optional[BaseAnomalyDetector]:
        """获取指定的异常检测器"""
        return self.detectors.get(algorithm_name)

    def detect_anomalies(self, data: np.ndarray, algorithm_name: AnomalyDetectionAlgorithmEnum) -> List[AnomalyResult]:
        """
        使用指定算法检测异常值
        
        Args:
            data: 数值数据NumPy数组
            algorithm_name: 算法名称 ('3-sigma', 'iqr', 'mad')
            
        Returns:
            异常检测结果列表
        """
        detector = self.get_detector(algorithm_name)
        if not detector:
            raise ValueError(f"Unknown algorithm: {algorithm_name.value}")

        return detector.detect_anomalies(data)

    def get_normal_range(self, data: np.ndarray, algorithm_name: AnomalyDetectionAlgorithmEnum) -> Optional[AnomalyRange]:
        """
        使用指定算法获取正常值范围
        
        Args:
            data: 数值数据NumPy数组
            algorithm_name: 算法名称 ('3-sigma', 'iqr', 'mad')
            
        Returns:
            正常值范围
        """
        detector = self.get_detector(algorithm_name)
        if not detector:
            raise ValueError(f"Unknown algorithm: {algorithm_name.value}")

        return detector.get_normal_range(data)

    def list_algorithms(self) -> List[AnomalyDetectionAlgorithmEnum]:
        """获取可用的算法列表"""
        return list(self.detectors.keys())
