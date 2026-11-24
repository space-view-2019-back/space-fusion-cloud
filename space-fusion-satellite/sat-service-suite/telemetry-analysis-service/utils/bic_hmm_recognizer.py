"""
BIC + HMM 卫星遥测参数模态识别器

核心思想:
  1. 对一维连续遥测时间序列, 遍历候选隐藏状态数 k ∈ [2, 6]
  2. 对每个 k 用 GaussianHMM 多随机初始化训练, 取最优 log-likelihood
  3. 用 BIC (Bayesian Information Criterion) 选取最优 k:
        BIC(k) = -2 · logL + p(k) · ln(N)
     其中自由参数数 p(k) = 2k² - 1 (含转移矩阵 + 均值/方差 + 初始分布)
  4. 用最优 k 重训 HMM, 用 Viterbi 解码状态序列
  5. 按各状态均值升序重映射成 1..k, 保证 mode_id 直观稳定
"""

import logging
from typing import Dict, List, Optional, Tuple

import numpy as np
from hmmlearn.hmm import GaussianHMM

from schemas.b_param_data import BParamData
from schemas.mode_recognition import ModeInfo, ModeRecognitionResult

logger = logging.getLogger(__name__)


# 候选状态数范围 (含两端)
MIN_STATE_COUNT: int = 2
MAX_STATE_COUNT: int = 6

# 数据点最小阈值 (低于此值不做模态识别)
MIN_SAMPLE_THRESHOLD: int = 20

# HMM 多随机初始化次数 (取最优似然)
N_INIT: int = 5

# HMM 最大迭代次数
MAX_ITER: int = 100

# HMM 收敛阈值
TOL: float = 1e-4

# HMM 发射概率协方差类型: "diag" 在样本量中等时表现稳健且计算快
COVARIANCE_TYPE: str = "diag"

# HMM 训练失败时的兜底状态数
DEFAULT_FALLBACK_STATE_COUNT: int = 3


class BicHmmRecognizer:
    """
    基于 BIC 与 GaussianHMM 的单参数模态识别器

    用法:
        recognizer = BicHmmRecognizer()
        result = recognizer.recognize(data_points)
        if result is not None:
            # result.optimal_state_count / result.modes / result.state_sequence
    """

    @staticmethod
    def _free_param_count(state_count: int) -> int:
        """
        计算 GaussianHMM 在给定状态数下的自由参数数量

        - 初始状态分布: k - 1
        - 转移矩阵: k * (k - 1)
        - 每个状态的发射高斯(均值 + diag 方差, dim1): k * 2

        总计: (k - 1) + k(k - 1) + 2k = 2k² - 1
        """
        return 2 * state_count * state_count - 1

    @staticmethod
    def _bic(log_likelihood: float, state_count: int, sample_count: int) -> float:
        """计算 BIC 评分 (越小越好)"""
        free_params = BicHmmRecognizer._free_param_count(state_count)
        return -2.0 * log_likelihood + free_params * np.log(sample_count)

    @staticmethod
    def _train_hmm(
            observations: np.ndarray,
            state_count: int,
    ) -> Optional[GaussianHMM]:
        """
        用多随机初始化训练 GaussianHMM, 返回最优 (似然最大) 的模型

        任意一次初始化失败 (singleton、似然非有限等) 不影响其他初始化。
        所有初始化都失败则返回 None。
        """
        best_model: Optional[GaussianHMM] = None
        best_score: float = -np.inf

        for seed in range(N_INIT):
            try:
                model = GaussianHMM(
                    n_components=state_count,
                    covariance_type=COVARIANCE_TYPE,
                    n_iter=MAX_ITER,
                    tol=TOL,
                    random_state=seed,
                )
                model.fit(observations)
                # 训练后用训练集评估似然, 挑选最优
                score = model.score(observations)
                if not np.isfinite(score):
                    continue
                if score > best_score:
                    best_score = score
                    best_model = model
            except Exception as exc:
                logger.debug(
                    "HMM 训练异常 (k=%d, seed=%d): %s",
                    state_count, seed, exc,
                )
                continue

        return best_model

    @staticmethod
    def _remap_states_by_mean(
            observations: np.ndarray,
            raw_states: np.ndarray,
            state_count: int,
    ) -> Tuple[np.ndarray, Dict[int, int]]:
        """
        按各状态均值升序重新映射模态编号

        原始状态编号是 hmmlearn 训练时的任意标签, 不具备语义顺序。
        这里按状态对应样本的均值升序, 把最小的映射为 1,
        最大的映射为 state_count, 返回映射字典。
        """
        state_means: Dict[int, float] = {}
        for state_idx in range(state_count):
            mask = raw_states == state_idx
            if mask.any():
                state_means[state_idx] = float(observations[mask].mean())
            else:
                # 极端情况: 某状态未分配到任何样本
                state_means[state_idx] = float("inf")

        sorted_states = sorted(state_means.keys(), key=lambda s: state_means[s])
        mapping: Dict[int, int] = {raw: new + 1 for new, raw in enumerate(sorted_states)}
        remapped = np.array([mapping[s] for s in raw_states], dtype=int)
        return remapped, mapping

    @staticmethod
    def _build_mode_infos(
            observations: np.ndarray,
            remapped_states: np.ndarray,
            state_count: int,
    ) -> List[ModeInfo]:
        """构建按 mode_id 升序的模态统计列表"""
        mode_infos: List[ModeInfo] = []
        for mode_id in range(1, state_count + 1):
            mask = remapped_states == mode_id
            if not mask.any():
                # 该模态未分配到任何样本 (极少见, 多因 HMM 收敛到退化状态)
                mode_infos.append(
                    ModeInfo(
                        mode_id=mode_id,
                        mean=0.0,
                        std=0.0,
                        count=0,
                        value_range=[0.0, 0.0],
                    )
                )
                continue

            values = observations[mask].astype(float)
            mode_infos.append(
                ModeInfo(
                    mode_id=mode_id,
                    mean=float(values.mean()),
                    std=float(values.std()),
                    count=int(values.size),
                    value_range=[float(values.min()), float(values.max())],
                )
            )
        return mode_infos

    def recognize(
            self,
            data_points: List[BParamData],
    ) -> Optional[ModeRecognitionResult]:
        """
        对单个参数的时间序列数据执行 BIC+HMM 模态识别

        Args:
            data_points: 单个参数的有序遥测数据点列表

        Returns:
            ModeRecognitionResult; 数据不足或全部 HMM 失败时返回 None
        """
        # 1. 按星上时间排序 (空值兜底为 1970-01-01), 与 anomaly_detection 保持一致
        sorted_points = sorted(
            data_points,
            key=lambda dp: dp.satellite_time or "1970-01-01",
        )

        # 2. 提取有效值
        valid_points: List[BParamData] = [
            dp for dp in sorted_points if dp.param_value is not None
        ]

        if len(valid_points) < MIN_SAMPLE_THRESHOLD:
            logger.warning(
                "参数有效样本数 %d 低于阈值 %d, 跳过模态识别",
                len(valid_points), MIN_SAMPLE_THRESHOLD,
            )
            return None

        observations = np.array(
            [dp.param_value for dp in valid_points], dtype=float
        ).reshape(-1, 1)
        sample_count = observations.shape[0]

        # 3. 遍历候选状态数, 计算 BIC
        bic_scores: Dict[int, float] = {}
        best_k: Optional[int] = None
        best_bic: float = float("inf")
        best_model: Optional[GaussianHMM] = None

        for k in range(MIN_STATE_COUNT, MAX_STATE_COUNT + 1):
            model = self._train_hmm(observations, k)
            if model is None:
                logger.warning("k=%d 所有初始化均失败", k)
                continue

            log_likelihood = float(model.score(observations))
            if not np.isfinite(log_likelihood):
                logger.warning("k=%d 似然非有限, 跳过", k)
                continue

            bic = self._bic(log_likelihood, k, sample_count)
            bic_scores[k] = bic

            if bic < best_bic:
                best_bic = bic
                best_k = k
                best_model = model

        # 4. 兜底: 全部候选均失败时使用默认 k 重训
        if best_model is None or best_k is None:
            logger.warning(
                "所有候选状态数训练均失败, 兜底使用 k=%d 重训",
                DEFAULT_FALLBACK_STATE_COUNT,
            )
            best_k = DEFAULT_FALLBACK_STATE_COUNT
            best_model = self._train_hmm(observations, best_k)
            if best_model is None:
                logger.error("兜底 k=%d 训练仍然失败, 返回 None", best_k)
                return None
            bic_scores[best_k] = float("nan")

        # 5. 解码并按均值升序重映射
        raw_states = best_model.predict(observations)
        remapped_states, _ = self._remap_states_by_mean(
            observations, raw_states, best_k,
        )

        # 6. 构建模态统计
        mode_infos = self._build_mode_infos(
            observations, remapped_states, best_k,
        )

        # 7. 组装完整状态序列 (与原始输入顺序对齐, 缺失点用 None 占位)
        state_sequence: List[Optional[int]] = [None] * len(sorted_points)
        satellite_times: List[Optional[str]] = [None] * len(sorted_points)
        valid_index = 0
        for i, dp in enumerate(sorted_points):
            if dp.param_value is None:
                continue
            state_sequence[i] = int(remapped_states[valid_index])
            valid_index += 1
            satellite_times[i] = (
                dp.satellite_time.isoformat() if dp.satellite_time else None
            )

        # 8. 取首个有效点的参数信息 (同一参数的所有点共用同一 para_code/para_name)
        first = sorted_points[0]
        return ModeRecognitionResult(
            param_id=first.param_id if first.param_id is not None else 0,
            para_code=first.para_code,
            para_name=first.para_name,
            optimal_state_count=best_k,
            bic_scores=bic_scores,
            modes=mode_infos,
            state_sequence=state_sequence,
            satellite_times=satellite_times,
        )