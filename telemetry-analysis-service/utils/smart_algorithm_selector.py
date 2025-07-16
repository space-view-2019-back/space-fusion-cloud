"""
智能算法选择器
基于数据分布特征自动选择最适合的异常检测算法
"""

import logging
from dataclasses import dataclass
from typing import List, Tuple, Optional, Dict, Any, cast

import numpy as np
from scipy.stats import normaltest, skew, kurtosis

from utils.anomaly_detection_tools import (
    AnomalyDetectionToolkit,
    AnomalyResult,
    AnomalyRange,
    MADDetector,
    IQRDetector,
    AnomalyDetectionAlgorithmEnum
)


@dataclass
class AlgorithmRecommendation:
    """算法推荐结果的封装对象"""
    algorithm: AnomalyDetectionAlgorithmEnum
    is_normal: bool
    reason: str


@dataclass
class AnalysisDetails:
    """数据分布分析的详细信息"""
    data_points: int  # 数据点数量
    algorithm_selection_reason: str  # 算法选择原因
    mean: Optional[float] = None  # 数据均值
    std_dev: Optional[float] = None  # 数据标准差
    skewness_evaluation: Optional[str] = None  # 偏度评估（如：近似对称, 轻度偏斜等）
    kurtosis_evaluation: Optional[str] = None  # 峰度评估（如：正常峰度, 轻度尖峰等）
    normality_test_sufficient: Optional[bool] = None  # 用于正态性检验的数据是否充足


@dataclass
class DistributionAnalysis:
    """数据分布分析结果"""
    is_normal: bool  # 是否为正态分布
    normality_test_statistic: float  # 正态性检验统计量
    normality_test_p_value: float  # 正态性检验p值
    skewness: float  # 偏度
    kurtosis: float  # 峰度
    recommended_algorithm: AnomalyDetectionAlgorithmEnum  # 推荐的算法
    analysis_details: AnalysisDetails  # 分析详情


class SmartAlgorithmSelector:
    """
    智能算法选择器
    
    根据数据的统计特性自动选择最适合的异常检测算法：
    - 正态分布且偏度小的数据：使用3σ算法
    - 偏度明显的数据：使用MAD算法
    - 分布未知或轻度偏斜：使用IQR算法
    
    选择逻辑：
    - 如果 p_normal > 0.05 AND abs(skewness) < 0.5 → 3σ算法
    - 如果 abs(skewness) >= 0.5 → MAD算法
    - 否则（分布未知或轻度偏斜）→ IQR算法
    """

    def __init__(self,
                 normality_alpha: float = 0.05,
                 skewness_threshold: float = 0.5,
                 min_data_points: int = 40):
        """
        初始化智能算法选择器
        
        Args:
            normality_alpha: 正态性检验的显著性水平，默认0.05
            skewness_threshold: 偏度阈值，默认0.5
            min_data_points: 进行正态性检验的最少数据点数
        """
        self.normality_alpha = normality_alpha
        self.skewness_threshold = skewness_threshold
        self.min_data_points = min_data_points

        # 初始化异常检测工具包
        self.anomaly_detection_toolkit = AnomalyDetectionToolkit()

        # 日志记录器
        self.logger = logging.getLogger("SmartAlgorithmSelector")

    def analyze_distribution(self, data: np.ndarray) -> DistributionAnalysis:
        """
        分析数据分布特征
        
        Args:
            data: 数值数据NumPy数组
            
        Returns:
            数据分布分析结果
        """
        if len(data) < 3:
            return DistributionAnalysis(
                is_normal=False,
                normality_test_statistic=0.0,
                normality_test_p_value=0.0,
                skewness=0.0,
                kurtosis=0.0,
                recommended_algorithm=AnomalyDetectionAlgorithmEnum.IQR,
                analysis_details=AnalysisDetails(
                    data_points=len(data),
                    algorithm_selection_reason=f"数据量不足（{len(data)}个点），无法进行有效分析"
                )
            )

        # 基本统计信息
        mean = np.mean(data)
        std_dev = np.std(data, ddof=1)

        # 计算偏度和峰度
        data_skewness = skew(data)

        # 计算峰度（使用Fisher定义，正态分布峰度为0）
        data_kurtosis = kurtosis(data, fisher=True)

        # 正态性检验
        normality_test_stat = 0.0
        normality_test_p = 0.0

        if len(data) >= self.min_data_points:
            try:
                # 使用D'Agostino-Pearson正态性检验
                normality_test_stat, normality_test_p = normaltest(data)

                self.logger.info(f"正态性检验结果: 统计量={normality_test_stat:.4f}, "
                                 f"p值={normality_test_p:.4f}")

            except Exception as e:
                self.logger.warning(f"正态性检验失败: {e}")
                normality_test_p = 0.0

        # 确定推荐算法和原因
        recommendation = self._determine_recommendation(
            normality_test_p, data_skewness, len(data)
        )

        # 构建分析详情
        analysis_details = AnalysisDetails(
            data_points=len(data),
            mean=float(mean),
            std_dev=float(std_dev),
            skewness_evaluation=self._evaluate_skewness(data_skewness),
            kurtosis_evaluation=self._evaluate_kurtosis(data_kurtosis),
            normality_test_sufficient=len(data) >= self.min_data_points,
            algorithm_selection_reason=recommendation.reason
        )

        return DistributionAnalysis(
            is_normal=recommendation.is_normal,
            normality_test_statistic=normality_test_stat,
            normality_test_p_value=normality_test_p,
            skewness=data_skewness,
            kurtosis=data_kurtosis,
            recommended_algorithm=recommendation.algorithm,
            analysis_details=analysis_details
        )

    def _determine_recommendation(self,
                                  normality_test_p: float,
                                  skewness: float,
                                  data_points: int) -> AlgorithmRecommendation:
        """
        根据数据特征确定推荐的异常检测算法、是否正态分布及推荐原因
        
        Args:
            normality_test_p: 正态性检验p值
            skewness: 偏度
            data_points: 数据点数量
            
        Returns:
            封装了推荐算法、是否正态分布及原因的对象
        """
        if data_points < self.min_data_points:
            return AlgorithmRecommendation(
                algorithm=AnomalyDetectionAlgorithmEnum.IQR,
                is_normal=False,
                reason=f"数据量不足（{data_points}个点），使用稳定的IQR算法"
            )

        if normality_test_p > self.normality_alpha and abs(skewness) < self.skewness_threshold:
            return AlgorithmRecommendation(
                algorithm=AnomalyDetectionAlgorithmEnum.THREE_SIGMA,
                is_normal=True,
                reason="数据近似正态分布：推荐使用3σ"
            )
        elif abs(skewness) >= self.skewness_threshold:
            return AlgorithmRecommendation(
                algorithm=AnomalyDetectionAlgorithmEnum.MAD,
                is_normal=False,
                reason="数据偏态明显：推荐使用MAD"
            )
        else:
            return AlgorithmRecommendation(
                algorithm=AnomalyDetectionAlgorithmEnum.IQR,
                is_normal=False,
                reason="分布未知或轻度偏斜：推荐使用IQR"
            )

    def select_and_detect(self, data: np.ndarray) -> Tuple[List[AnomalyResult], DistributionAnalysis]:
        """
        智能选择算法并执行异常检测
        
        Args:
            data: 数值数据NumPy数组
            
        Returns:
            (异常检测结果列表, 分布分析结果)
        """
        # 分析数据分布
        distribution_analysis = self.analyze_distribution(data)

        # 使用推荐算法进行异常检测
        algorithm_name = distribution_analysis.recommended_algorithm

        # 特殊处理：当推荐MAD算法时，检查MAD值是否为0
        if algorithm_name == AnomalyDetectionAlgorithmEnum.MAD:
            detector = self.anomaly_detection_toolkit.get_detector(AnomalyDetectionAlgorithmEnum.MAD)
            if detector:
                mad_detector = cast(MADDetector, detector)
                _, mad = mad_detector.calculate_mad_stats(data)
                if mad == 0:
                    # MAD=0时，数据过于集中，MAD算法不适用，切换到IQR算法
                    algorithm_name = AnomalyDetectionAlgorithmEnum.IQR
                    distribution_analysis.recommended_algorithm = AnomalyDetectionAlgorithmEnum.IQR

                    # 更新算法选择原因
                    original_reason = distribution_analysis.analysis_details.algorithm_selection_reason
                    distribution_analysis.analysis_details.algorithm_selection_reason = (
                        f"原推荐MAD算法，但MAD=0表明数据过于集中，自动切换到IQR算法。原因：{original_reason}"
                    )

                    self.logger.info(f"检测到MAD=0，自动从MAD算法切换到IQR算法")

        # 特殊处理：当推荐IQR算法时，检查IQR值是否为0
        if algorithm_name == AnomalyDetectionAlgorithmEnum.IQR:
            detector = self.anomaly_detection_toolkit.get_detector(AnomalyDetectionAlgorithmEnum.IQR)
            if detector:
                iqr_detector = cast(IQRDetector, detector)
                _, _, iqr, _, _ = iqr_detector.calculate_iqr_stats(data)
                if iqr == 0:
                    # IQR=0时，数据过于集中，IQR算法过于敏感，切换到3-sigma算法
                    algorithm_name = AnomalyDetectionAlgorithmEnum.THREE_SIGMA
                    distribution_analysis.recommended_algorithm = AnomalyDetectionAlgorithmEnum.THREE_SIGMA

                    # 更新算法选择原因
                    original_reason = distribution_analysis.analysis_details.algorithm_selection_reason
                    distribution_analysis.analysis_details.algorithm_selection_reason = (
                        f"原推荐IQR算法，但IQR=0表明数据过于集中，IQR算法过于敏感，自动切换到3-sigma算法。原因：{original_reason}"
                    )

                    self.logger.info(f"检测到IQR=0，自动从IQR算法切换到3-sigma算法")

        try:
            anomaly_results = self.anomaly_detection_toolkit.detect_anomalies(data, algorithm_name)

            self.logger.info(f"使用 {algorithm_name.value} 算法检测异常")

            return anomaly_results, distribution_analysis

        except Exception as e:
            self.logger.error(f"使用 {algorithm_name.value} 算法检测异常失败: {e}")
            # 如果算法执行失败，返回空结果
            return [], distribution_analysis

    def get_normal_range(self, data: np.ndarray, algorithm_name: Optional[AnomalyDetectionAlgorithmEnum] = None) -> Optional[AnomalyRange]:
        """
        获取正常值范围
        
        Args:
            data: 数值数据NumPy数组
            algorithm_name: 指定算法名称，如果为None则自动选择
            
        Returns:
            正常值范围
        """
        if algorithm_name is None:
            distribution_analysis = self.analyze_distribution(data)
            algorithm_name = distribution_analysis.recommended_algorithm

        return self.anomaly_detection_toolkit.get_normal_range(data, algorithm_name)

    def _evaluate_skewness(self, skewness: float) -> str:
        """评估偏度"""
        if abs(skewness) < 0.5:
            return "近似对称"
        elif abs(skewness) < 1.0:
            return "轻度偏斜"
        elif abs(skewness) < 2.0:
            return "中度偏斜"
        else:
            return "严重偏斜"

    def _evaluate_kurtosis(self, kurtosis: float) -> str:
        """评估峰度"""
        if kurtosis < -1:
            return "扁平分布"
        elif kurtosis < 1:
            return "正常峰度"
        elif kurtosis < 3:
            return "轻度尖峰"
        else:
            return "严重尖峰"

    def get_algorithm_statistics(self) -> Dict[str, Any]:
        """获取算法选择统计信息"""
        return {
            'available_algorithms': self.anomaly_detection_toolkit.list_algorithms(),
            'normality_alpha': self.normality_alpha,
            'skewness_threshold': self.skewness_threshold,
            'min_data_points': self.min_data_points,
            'algorithm_config': {
                'normal_distribution': {
                    'primary': AnomalyDetectionAlgorithmEnum.THREE_SIGMA.value,
                    'fallback': AnomalyDetectionAlgorithmEnum.IQR.value,
                },
                'skewed_distribution': {
                    'primary': AnomalyDetectionAlgorithmEnum.MAD.value,
                    'fallback': AnomalyDetectionAlgorithmEnum.IQR.value,
                },
                'unknown_distribution': {
                    'primary': AnomalyDetectionAlgorithmEnum.IQR.value,
                    'fallback': AnomalyDetectionAlgorithmEnum.MAD.value,
                },
                'insufficient_data': {
                    'primary': AnomalyDetectionAlgorithmEnum.IQR.value,  # 数据量不足时IQR比MAD更稳定
                    'fallback': AnomalyDetectionAlgorithmEnum.MAD.value,
                }
            },
            'selection_logic': {
                '3-sigma': f"p_normal > {self.normality_alpha} AND |skewness| < {self.skewness_threshold}",
                'mad': f"|skewness| >= {self.skewness_threshold}",
                'iqr': "分布未知或轻度偏斜（其他情况）"
            }
        }
