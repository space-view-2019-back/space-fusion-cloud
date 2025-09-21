"""
模态识别服务层
基于HMM（隐马尔可夫模型）+ BIC（贝叶斯信息准则）的智能时序模态识别算法
"""

import logging
from dataclasses import dataclass
from typing import List, Dict, Any, Tuple, Optional
import numpy as np
from hmmlearn import hmm
import warnings

# 忽略hmmlearn的收敛警告
warnings.filterwarnings("ignore", category=UserWarning, module="hmmlearn")


@dataclass
class ModalInfo:
    """模态信息数据类"""
    modal_id: int  # 模态编号（按均值排序后从1开始）
    original_modal_id: int  # HMM模型原始状态ID
    weight: float  # 模态权重（稳态概率）
    mean: float  # 模态均值
    std: float  # 模态标准差
    min_value: float  # 模态最小值
    max_value: float  # 模态最大值
    confidence_interval: Tuple[float, float]  # 95%置信区间
    sample_count: int  # 模态内样本数量
    transition_from: Dict[int, float]  # 从其他状态转入的概率
    transition_to: Dict[int, float]  # 转出到其他状态的概率


@dataclass
class ModalDetectionResult:
    """模态识别结果数据类"""
    optimal_modal_count: int  # 最优模态数量
    bic_scores: List[float]  # 各模态数量对应的BIC分数
    modal_infos: List[ModalInfo]  # 各模态详细信息
    sample_modal_labels: List[int]  # 每个样本的模态标签（与modal_infos中的modal_id对应）
    model_quality_score: float  # 模型质量评分（0-1）
    data_points: int  # 原始数据点数量
    algorithm_status: str  # 算法执行状态描述
    transition_matrix: Optional[List[List[float]]]  # 状态转移矩阵
    stationary_probabilities: Optional[List[float]]  # 稳态概率


class ModalDetectionService:
    """
    模态识别服务类
    
    使用HMM+BIC算法进行自适应时序模态识别：
    - 自动确定最优状态数量（1-10个）
    - 计算各状态的统计特征和转移概率
    - 对每个时间点进行状态标签分配
    - 提供模型质量评估和状态转移分析
    """

    def __init__(self, 
                 max_modals: int = 10,
                 min_samples_per_modal: int = 5,
                 convergence_tolerance: float = 1e-3,
                 max_iterations: int = 200):
        """
        初始化模态识别服务
        
        Args:
            max_modals: 最大模态数量
            min_samples_per_modal: 每个模态最少样本数
            convergence_tolerance: 收敛容差
            max_iterations: 最大迭代次数
        """
        self.max_modals = max_modals
        self.min_samples_per_modal = min_samples_per_modal
        self.convergence_tolerance = convergence_tolerance
        self.max_iterations = max_iterations
        
        self.logger = logging.getLogger("ModalDetectionService")
        
        # 统计信息
        self.detection_stats = {
            'total_detections': 0,
            'successful_detections': 0,
            'modal_distribution': {}  # {modal_count: frequency}
        }

    def detect_modals(self, data: List[float]) -> ModalDetectionResult:
        """
        执行时序模态识别（自动选择最优K值）
        
        Args:
            data: 时序数据列表（按时间顺序排列的数值数据）
            
        Returns:
            ModalDetectionResult: 模态识别结果
        """
        self.logger.info(f"开始时序模态识别，数据点数量: {len(data)}")
        
        # 数据预处理和验证
        processed_data = self._preprocess_data(data)
        if processed_data is None:
            return self._create_error_result(len(data), "数据预处理失败")
        
        # 执行BIC模型选择
        try:
            optimal_modal_count, bic_scores, best_model = self._select_optimal_modal_count(processed_data)

            if best_model is None:
                return self._create_error_result(len(data), "HMM模型训练失败")

            # 获取状态序列（Viterbi解码）
            modal_labels = best_model.predict(processed_data.reshape(-1, 1))

            # 获取转移矩阵和稳态概率
            transition_matrix = best_model.transmat_.tolist()
            stationary_probs = self._calculate_stationary_probabilities(best_model.transmat_)

            # 构建所有理论上的模态信息
            modal_infos = self._build_modal_infos(processed_data, modal_labels, best_model, optimal_modal_count)

            # 过滤掉没有样本的模态
            modal_infos_with_samples = [info for info in modal_infos if info.sample_count > 0]

            # 为剩余的模态重新分配ID
            for i, info in enumerate(modal_infos_with_samples):
                info.modal_id = i + 1

            # 创建与过滤后模态对齐的样本标签
            sorted_labels = self._remap_labels(modal_labels, modal_infos_with_samples)

            # 计算模型质量评分
            quality_score = self._calculate_model_quality(best_model, processed_data.reshape(-1, 1))

            # 更新统计信息，使用最终的模态数量
            final_modal_count = len(modal_infos_with_samples)
            self._update_statistics(final_modal_count, True)
            
            # 更新算法状态描述
            algorithm_status = f"成功识别 {final_modal_count} 个时序状态"
            if final_modal_count < optimal_modal_count:
                algorithm_status += f" (过滤了 {optimal_modal_count - final_modal_count} 个无样本状态)"

            result = ModalDetectionResult(
                optimal_modal_count=final_modal_count,
                bic_scores=bic_scores,
                modal_infos=modal_infos_with_samples,
                sample_modal_labels=sorted_labels.tolist(),
                model_quality_score=quality_score,
                data_points=len(data),
                algorithm_status=algorithm_status,
                transition_matrix=transition_matrix,
                stationary_probabilities=stationary_probs.tolist() if stationary_probs is not None else None
            )

            self.logger.info(f"时序模态识别完成，{algorithm_status}，质量评分: {quality_score:.3f}")
            return result

        except Exception as e:
            self.logger.error(f"时序模态识别过程中发生错误: {e}")
            self._update_statistics(0, False)
            return self._create_error_result(len(data), f"算法执行错误: {str(e)}")

    def detect_modals_with_k(self, data: List[float], k: int) -> ModalDetectionResult:
        """
        执行时序模态识别（指定固定K值）
        
        Args:
            data: 时序数据列表（按时间顺序排列的数值数据）
            k: 指定的状态数量
            
        Returns:
            ModalDetectionResult: 模态识别结果
        """
        self.logger.info(f"开始时序模态识别，数据点数量: {len(data)}, 指定K值: {k}")
        
        # 数据预处理和验证
        processed_data = self._preprocess_data(data)
        if processed_data is None:
            return self._create_error_result(len(data), "数据预处理失败")
        
        # 验证K值的合理性
        if k < 1:
            return self._create_error_result(len(data), f"K值必须大于0，当前K值: {k}")
        
        max_reasonable_k = len(processed_data) // self.min_samples_per_modal
        if k > max_reasonable_k:
            self.logger.warning(f"指定的K值 {k} 可能过大，建议最大值: {max_reasonable_k}")
        
        # 训练指定K值的HMM模型
        try:
            model, bic_score = self._train_hmm_with_k(processed_data, k)

            if model is None:
                return self._create_error_result(len(data), f"训练K={k}的HMM模型失败")

            # 获取状态序列（Viterbi解码）
            modal_labels = model.predict(processed_data.reshape(-1, 1))

            # 获取转移矩阵和稳态概率
            transition_matrix = model.transmat_.tolist()
            stationary_probs = self._calculate_stationary_probabilities(model.transmat_)

            # 构建所有理论上的模态信息
            modal_infos = self._build_modal_infos(processed_data, modal_labels, model, k)

            # 过滤掉没有样本的模态
            modal_infos_with_samples = [info for info in modal_infos if info.sample_count > 0]

            # 为剩余的模态重新分配ID
            for i, info in enumerate(modal_infos_with_samples):
                info.modal_id = i + 1

            # 创建与过滤后模态对齐的样本标签
            sorted_labels = self._remap_labels(modal_labels, modal_infos_with_samples)

            # 计算模型质量评分
            quality_score = self._calculate_model_quality(model, processed_data.reshape(-1, 1))

            # 更新统计信息，使用最终的模态数量
            final_modal_count = len(modal_infos_with_samples)
            self._update_statistics(final_modal_count, True)
            
            # 更新算法状态描述
            algorithm_status = f"成功训练K={k}的HMM模型，识别 {final_modal_count} 个时序状态"
            if final_modal_count < k:
                algorithm_status += f" (过滤了 {k - final_modal_count} 个无样本状态)"

            result = ModalDetectionResult(
                optimal_modal_count=final_modal_count,
                bic_scores=[bic_score],  # 只有一个BIC分数
                modal_infos=modal_infos_with_samples,
                sample_modal_labels=sorted_labels.tolist(),
                model_quality_score=quality_score,
                data_points=len(data),
                algorithm_status=algorithm_status,
                transition_matrix=transition_matrix,
                stationary_probabilities=stationary_probs.tolist() if stationary_probs is not None else None
            )

            self.logger.info(f"指定K值的时序模态识别完成，{algorithm_status}，质量评分: {quality_score:.3f}")
            return result

        except Exception as e:
            self.logger.error(f"指定K值的时序模态识别过程中发生错误: {e}")
            self._update_statistics(0, False)
            return self._create_error_result(len(data), f"算法执行错误: {str(e)}")

    def _train_hmm_with_k(self, data: np.ndarray, k: int) -> Tuple[Optional[hmm.GaussianHMM], float]:
        """
        训练指定K值的HMM模型
        
        Args:
            data: 预处理后的时序数据
            k: 指定的状态数量
            
        Returns:
            (训练好的模型, BIC分数)
        """
        try:
            # 训练HMM模型
            model = hmm.GaussianHMM(
                n_components=k,
                covariance_type="full",
                tol=self.convergence_tolerance,
                n_iter=self.max_iterations,
                random_state=42,
                init_params="kmeans"
            )
            
            # 拟合时序数据
            model.fit(data.reshape(-1, 1))
            
            # 计算BIC分数
            log_likelihood = model.score(data.reshape(-1, 1))
            n_params = self._get_n_parameters(model)
            bic_score = -2 * log_likelihood * len(data) + n_params * np.log(len(data))
            
            self.logger.debug(f"K={k}: BIC = {bic_score:.2f}, LL = {log_likelihood:.2f}")
            
            return model, bic_score
            
        except Exception as e:
            self.logger.warning(f"训练K={k}的HMM模型失败: {e}")
            return None, float('inf')

    def _preprocess_data(self, data: List[float]) -> Optional[np.ndarray]:
        """
        数据预处理
        
        Args:
            data: 原始时序数据
            
        Returns:
            预处理后的数据数组，失败时返回None
        """
        try:
            # 过滤无效值
            valid_data = [x for x in data if x is not None and not np.isnan(x) and not np.isinf(x)]
            
            if len(valid_data) < self.min_samples_per_modal:
                self.logger.warning(f"有效数据点不足，需要至少 {self.min_samples_per_modal} 个，实际 {len(valid_data)} 个")
                return None
            
            # 转换为numpy数组
            data_array = np.array(valid_data)
            
            # 检查数据方差
            if np.var(data_array) < 1e-10:
                self.logger.warning("数据方差过小，可能为常数序列")
                return None
            
            self.logger.debug(f"时序数据预处理完成，有效数据点: {len(valid_data)}")
            return data_array
            
        except Exception as e:
            self.logger.error(f"时序数据预处理失败: {e}")
            return None

    def _select_optimal_modal_count(self, data: np.ndarray) -> Tuple[int, List[float], Optional[hmm.GaussianHMM]]:
        """
        使用BIC准则选择最优状态数量
        
        Args:
            data: 预处理后的时序数据
            
        Returns:
            (最优状态数量, BIC分数列表, 最佳模型)
        """
        # 确定状态数量搜索范围
        max_reasonable_modals = min(self.max_modals, len(data) // self.min_samples_per_modal)
        modal_range = range(1, max_reasonable_modals + 1)
        
        bic_scores = []
        models = []
        
        self.logger.debug(f"开始BIC模型选择，测试状态数量范围: 1-{max_reasonable_modals}")
        
        for n_modals in modal_range:
            try:
                # 训练HMM模型
                model = hmm.GaussianHMM(
                    n_components=n_modals,
                    covariance_type="full",
                    tol=self.convergence_tolerance,
                    n_iter=self.max_iterations,
                    random_state=42,
                    init_params="kmeans"
                )
                
                # 拟合时序数据
                model.fit(data.reshape(-1, 1))
                
                # 计算BIC分数
                log_likelihood = model.score(data.reshape(-1, 1))
                n_params = self._get_n_parameters(model)
                bic_score = -2 * log_likelihood * len(data) + n_params * np.log(len(data))
                
                bic_scores.append(bic_score)
                models.append(model)
                
                self.logger.debug(f"状态数量 {n_modals}: BIC = {bic_score:.2f}, LL = {log_likelihood:.2f}")
                
            except Exception as e:
                self.logger.warning(f"训练 {n_modals} 个状态的HMM模型失败: {e}")
                bic_scores.append(float('inf'))
                models.append(None)
        
        # 选择BIC最小的模型
        if not bic_scores or all(score == float('inf') for score in bic_scores):
            self.logger.error("所有HMM模型训练都失败了")
            return 1, [], None
        
        optimal_index = np.argmin(bic_scores)
        optimal_modal_count = optimal_index + 1
        best_model = models[optimal_index]
        
        self.logger.info(f"BIC选择结果: 最优状态数量 = {optimal_modal_count}, 最小BIC = {bic_scores[optimal_index]:.2f}")
        
        return optimal_modal_count, bic_scores, best_model

    def _get_n_parameters(self, model: hmm.GaussianHMM) -> int:
        """计算HMM模型参数数量"""
        n_states = model.n_components
        n_features = 1  # 单变量时序数据
        
        # 转移概率矩阵参数：n_states * (n_states - 1)
        transition_params = n_states * (n_states - 1)
        
        # 初始状态概率：n_states - 1
        start_params = n_states - 1
        
        # 发射参数：均值和方差
        if model.covariance_type == "full":
            emission_params = n_states * (n_features + n_features * (n_features + 1) // 2)
        elif model.covariance_type == "diag":
            emission_params = n_states * (n_features + n_features)
        else:  # spherical or tied
            emission_params = n_states * (n_features + 1)
        
        return transition_params + start_params + emission_params

    def _calculate_stationary_probabilities(self, transition_matrix: np.ndarray) -> Optional[np.ndarray]:
        """计算稳态概率"""
        try:
            # 求解方程 π = π * P, 其中 π 是稳态概率向量，P 是转移矩阵
            eigenvalues, eigenvectors = np.linalg.eig(transition_matrix.T)
            stationary_index = np.argmax(eigenvalues.real)
            stationary_vector = eigenvectors[:, stationary_index].real
            stationary_probabilities = stationary_vector / np.sum(stationary_vector)
            return np.abs(stationary_probabilities)
        except Exception as e:
            self.logger.warning(f"计算稳态概率失败: {e}")
            return None

    def _build_modal_infos(self,
                          original_data: np.ndarray,
                          modal_labels: np.ndarray,
                          model: hmm.GaussianHMM,
                          n_modals: int) -> List[ModalInfo]:
        """
        构建模态信息列表

        Args:
            original_data: 原始时序数据
            modal_labels: 状态标签序列
            model: 训练好的HMM模型
            n_modals: 状态数量

        Returns:
            模态信息列表
        """
        modal_infos = []
        data_array = np.array(original_data)

        # 计算稳态概率
        stationary_probs = self._calculate_stationary_probabilities(model.transmat_)
        if stationary_probs is None:
            stationary_probs = np.ones(n_modals) / n_modals

        for state_id in range(n_modals):
            # 从HMM模型获取发射参数
            state_mean = model.means_[state_id, 0]
            state_var = model.covars_[state_id, 0, 0]
            state_std = np.sqrt(state_var)
            state_weight = stationary_probs[state_id]

            # 计算95%置信区间（基于高斯分布）
            confidence_lower = state_mean - 1.96 * state_std
            confidence_upper = state_mean + 1.96 * state_std

            # 获取该状态的实际样本
            state_samples = data_array[modal_labels == state_id]
            sample_count = len(state_samples)

            # 计算实际样本统计（如果存在）
            if sample_count > 0:
                actual_min = float(np.min(state_samples))
                actual_max = float(np.max(state_samples))
            else:
                actual_min = np.nan
                actual_max = np.nan

            # 计算转移概率
            transition_from = {}
            transition_to = {}
            for from_state in range(n_modals):
                if from_state != state_id:
                    transition_from[from_state + 1] = float(model.transmat_[from_state, state_id])
                    transition_to[from_state + 1] = float(model.transmat_[state_id, from_state])

            modal_info = ModalInfo(
                modal_id=-1,  # 临时ID，稍后重新分配
                original_modal_id=state_id,
                weight=float(state_weight),
                mean=float(state_mean),
                std=float(state_std),
                min_value=actual_min,
                max_value=actual_max,
                confidence_interval=(float(confidence_lower), float(confidence_upper)),
                sample_count=sample_count,
                transition_from=transition_from,
                transition_to=transition_to
            )

            modal_infos.append(modal_info)

        # 按模态均值排序
        modal_infos.sort(key=lambda x: x.mean)

        # 重新分配模态ID
        for i, modal_info in enumerate(modal_infos):
            modal_info.modal_id = i + 1

        return modal_infos

    def _remap_labels(self, original_labels: np.ndarray, sorted_modal_infos: List[ModalInfo]) -> np.ndarray:
        """
        将原始HMM标签重新映射为排序后的模态ID
        
        Args:
            original_labels: HMM模型预测的原始状态序列
            sorted_modal_infos: 已按均值排序的模态信息列表
            
        Returns:
            重新映射后的标签数组
        """
        # 创建一个从原始ID到新ID的映射
        label_map = {info.original_modal_id: info.modal_id for info in sorted_modal_infos}
        
        # 使用映射转换标签
        remapped_labels = np.vectorize(label_map.get)(original_labels)
        
        # 将None替换为-1，表示不属于任何有效模态
        if remapped_labels.dtype == object:
            remapped_labels[remapped_labels == None] = -1
            remapped_labels = remapped_labels.astype(int)

        return remapped_labels

    def _calculate_model_quality(self, model: hmm.GaussianHMM, data: np.ndarray) -> float:
        """
        计算HMM模型质量评分
        
        Args:
            model: 训练好的HMM模型
            data: 输入时序数据
            
        Returns:
            质量评分（0-1）
        """
        try:
            # 计算对数似然
            log_likelihood = model.score(data)
            
            # 计算模型收敛性
            convergence_score = 1.0 if hasattr(model, 'monitor_') and model.monitor_.converged else 0.8
            
            # 计算状态分离度（状态间距离 vs 状态内方差）
            if len(model.means_) > 1:
                means = model.means_.flatten()
                mean_distances = []
                for i in range(len(means)):
                    for j in range(i + 1, len(means)):
                        mean_distances.append(abs(means[i] - means[j]))
                
                avg_mean_distance = np.mean(mean_distances)
                avg_std = np.mean([np.sqrt(cov[0, 0]) for cov in model.covars_])
                separation_score = min(1.0, avg_mean_distance / (2 * avg_std))
            else:
                separation_score = 1.0
            
            # 计算转移矩阵的合理性（非退化）
            transition_score = 1.0
            if model.transmat_.shape[0] > 1:
                # 检查是否有过于稀疏的转移矩阵
                min_transition = np.min(model.transmat_[model.transmat_ > 0])
                if min_transition < 0.01:
                    transition_score = 0.7
            
            # 综合评分
            quality_score = (convergence_score * 0.3 + separation_score * 0.4 + transition_score * 0.3)
            
            return max(0.0, min(1.0, quality_score))
            
        except Exception as e:
            self.logger.warning(f"计算HMM模型质量评分失败: {e}")
            return 0.5  # 默认中等质量

    def _create_error_result(self, data_points: int, error_message: str) -> ModalDetectionResult:
        """创建错误结果"""
        return ModalDetectionResult(
            optimal_modal_count=1,
            bic_scores=[],
            modal_infos=[],
            sample_modal_labels=[],
            model_quality_score=0.0,
            data_points=data_points,
            algorithm_status=f"识别失败: {error_message}",
            transition_matrix=None,
            stationary_probabilities=None
        )

    def _update_statistics(self, modal_count: int, success: bool):
        """更新统计信息"""
        self.detection_stats['total_detections'] += 1
        
        if success:
            self.detection_stats['successful_detections'] += 1
            
            if modal_count not in self.detection_stats['modal_distribution']:
                self.detection_stats['modal_distribution'][modal_count] = 0
            self.detection_stats['modal_distribution'][modal_count] += 1

    def get_service_statistics(self) -> Dict[str, Any]:
        """获取服务统计信息"""
        total = self.detection_stats['total_detections']
        success_rate = (self.detection_stats['successful_detections'] / total * 100) if total > 0 else 0
        
        return {
            'total_detections': total,
            'successful_detections': self.detection_stats['successful_detections'],
            'success_rate': f"{success_rate:.1f}%",
            'modal_distribution': self.detection_stats['modal_distribution'],
            'service_config': {
                'max_modals': self.max_modals,
                'min_samples_per_modal': self.min_samples_per_modal,
                'convergence_tolerance': self.convergence_tolerance,
                'max_iterations': self.max_iterations
            }
        }

    def generate_modal_report(self, result: ModalDetectionResult) -> str:
        """
        生成时序模态识别文本报告
        
        Args:
            result: 模态识别结果
            
        Returns:
            文本报告
        """
        report_lines = []
        
        # 报告头部
        report_lines.append("=" * 80)
        report_lines.append("时序模态识别分析报告 (HMM + BIC)")
        report_lines.append("=" * 80)
        
        # 基本信息
        report_lines.append(f"\n基本信息:")
        report_lines.append(f"  - 数据点数量: {result.data_points}")
        report_lines.append(f"  - 识别状态数量: {result.optimal_modal_count}")
        report_lines.append(f"  - 模型质量评分: {result.model_quality_score:.3f}")
        report_lines.append(f"  - 算法状态: {result.algorithm_status}")
        
        # BIC选择过程
        if result.bic_scores:
            report_lines.append(f"\nBIC模型选择:")
            for i, bic_score in enumerate(result.bic_scores):
                marker = " ← 最优" if i == result.optimal_modal_count - 1 else ""
                report_lines.append(f"  - {i+1}个状态: BIC = {bic_score:.2f}{marker}")
        
        # 状态转移矩阵
        if result.transition_matrix:
            report_lines.append(f"\n状态转移矩阵:")
            for i, row in enumerate(result.transition_matrix):
                formatted_row = [f"{val:.3f}" for val in row]
                report_lines.append(f"  状态{i+1} -> {formatted_row}")
        
        # 稳态概率
        if result.stationary_probabilities:
            report_lines.append(f"\n稳态概率:")
            for i, prob in enumerate(result.stationary_probabilities):
                report_lines.append(f"  - 状态{i+1}: {prob:.3f} ({prob * 100:.1f}%)")
        
        # 详细状态信息
        if result.modal_infos:
            report_lines.append(f"\n状态详细信息:")
            report_lines.append("-" * 80)
            
            for modal_info in result.modal_infos:
                report_lines.append(f"\n状态 {modal_info.modal_id}:")
                report_lines.append(f"  - 稳态概率: {modal_info.weight:.3f} ({modal_info.weight * 100:.1f}%)")
                report_lines.append(f"  - 样本数量: {modal_info.sample_count}")
                report_lines.append(f"  - 均值: {modal_info.mean:.4f}")
                report_lines.append(f"  - 标准差: {modal_info.std:.4f}")
                if modal_info.sample_count > 0:
                    report_lines.append(f"  - 实际范围: [{modal_info.min_value:.4f}, {modal_info.max_value:.4f}]")
                else:
                    report_lines.append(f"  - 实际范围: 无样本")
                report_lines.append(
                    f"  - 95%置信区间: [{modal_info.confidence_interval[0]:.4f}, {modal_info.confidence_interval[1]:.4f}]")
                
                # 转移概率信息
                if modal_info.transition_from:
                    transitions_from = [f"状态{k}({v:.3f})" for k, v in modal_info.transition_from.items() if v > 0.01]
                    if transitions_from:
                        report_lines.append(f"  - 主要转入: {', '.join(transitions_from)}")
                
                if modal_info.transition_to:
                    transitions_to = [f"状态{k}({v:.3f})" for k, v in modal_info.transition_to.items() if v > 0.01]
                    if transitions_to:
                        report_lines.append(f"  - 主要转出: {', '.join(transitions_to)}")

        return "\n".join(report_lines)
