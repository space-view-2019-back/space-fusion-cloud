"""
多变量 BIC + HMM 卫星遥测参数模态识别器 (主参数-参考参数成对检测版)

核心思路:
  1. 对每个候选参数先训练单变量 HMM, 解码状态序列
  2. 对每个 (primary, reference) 组合计算状态序列的归一化互信息 (NMI)
  3. 仅对 NMI >= 阈值的参数对, 运行多变量 BIC+HMM 联合识别
  4. 联合识别后, 提取"主参数的正常状态"与各参考参数的数值正常范围

多变量 BIC+HMM 与单变量 BIC 的区别:
  1. 观测矩阵形状为 (N, 2)
  2. BIC 自由参数随维度调整: p(k) = 2k² + 2kD - k - 1
  3. 重映射按联合均值向量 L2 范数升序
  4. 统计各参数在该联合模态下的贡献
"""

import logging
import math
import statistics
from collections import Counter
from datetime import datetime, timedelta
from typing import Dict, List, Optional, Tuple

import numpy as np
from hmmlearn.hmm import GaussianHMM

from schemas.b_param_data import BParamData
from schemas.joint_mode_recognition import (
    JointModeInfo,
    JointModeRecognitionRequest,
    JointModeRecognitionResult,
    NormalModeSummary,
    ParamContribution,
)
from utils.bic_hmm_recognizer import (
    DEFAULT_FALLBACK_STATE_COUNT,
    MAX_STATE_COUNT,
    MIN_SAMPLE_THRESHOLD,
    MIN_STATE_COUNT,
    N_INIT,
)

logger = logging.getLogger(__name__)


# 最小重采样周期 (秒): 防止高频采样 (如 100Hz) 导致样本爆炸
MIN_RESAMPLE_PERIOD_SECONDS: float = 1.0

# 参数对 NMI 阈值: 超过该值才认为存在模态关系, 触发联合识别
PAIR_NMI_THRESHOLD: float = 0.3

# 正常值范围采用 N 倍 sigma (与现有异常检测保持一致)
NORMAL_RANGE_SIGMA_MULTIPLIER: float = 2.0


class JointBicHmmRecognizer:
    """
    基于 BIC 与多变量 GaussianHMM 的成对自动检测模态识别器

    可通过构造函数注入单变量识别器实例, 避免在每次调用 _recognize_single
    时重复创建 BicHmmRecognizer 对象 (无状态对象复用是良好的工程实践)。
    """

    def __init__(
            self,
            single_recognizer: Optional["BicHmmRecognizer"] = None,
    ):
        """
        Args:
            single_recognizer: 单变量识别器实例; 若为 None 则在首次使用时创建
        """
        self._single_recognizer = single_recognizer

    def _get_single_recognizer(self) -> "BicHmmRecognizer":
        """懒加载单变量识别器 (避免循环导入)"""
        if self._single_recognizer is None:
            from utils.bic_hmm_recognizer import BicHmmRecognizer
            self._single_recognizer = BicHmmRecognizer()
        return self._single_recognizer

    @staticmethod
    def _free_param_count(state_count: int, feature_dim: int) -> int:
        """
        计算多变量 GaussianHMM 在给定 (k, D) 下的自由参数数量

        - 初始状态分布: k - 1
        - 转移矩阵: k * (k - 1)
        - 发射均值向量: k * D
        - 发射方差 (diag): k * D

        总计: (k-1) + k(k-1) + kD + kD = 2k² + 2kD - k - 1
        """
        return (
                2 * state_count * state_count
                + 2 * state_count * feature_dim
                - state_count
                - 1
        )

    @staticmethod
    def _bic(
            log_likelihood: float,
            state_count: int,
            feature_dim: int,
            sample_count: int,
    ) -> float:
        """计算多变量 HMM 的 BIC 评分"""
        free_params = JointBicHmmRecognizer._free_param_count(state_count, feature_dim)
        return -2.0 * log_likelihood + free_params * np.log(sample_count)

    @staticmethod
    def _train_hmm(
            observations: np.ndarray,
            state_count: int,
    ) -> Optional[GaussianHMM]:
        """多随机初始化训练 GaussianHMM, 返回最优 (似然最大) 的模型"""
        best_model: Optional[GaussianHMM] = None
        best_score: float = -np.inf

        for seed in range(N_INIT):
            try:
                model = GaussianHMM(
                    n_components=state_count,
                    covariance_type="diag",
                    n_iter=100,
                    tol=1e-4,
                    random_state=seed,
                )
                model.fit(observations)
                score = model.score(observations)
                if not np.isfinite(score):
                    continue
                if score > best_score:
                    best_score = score
                    best_model = model
            except Exception as exc:
                logger.debug(
                    "联合 HMM 训练异常 (k=%d, seed=%d): %s",
                    state_count, seed, exc,
                )
                continue

        return best_model

    @staticmethod
    def _compute_nmi(seq_a: List[int], seq_b: List[int]) -> float:
        """
        计算两个离散状态序列的归一化互信息 (NMI)

        NMI = 2·I(A,B) / (H(A) + H(B)), 范围 [0, 1]
        """
        n = len(seq_a)
        if n == 0 or n != len(seq_b):
            return 0.0

        joint = Counter(zip(seq_a, seq_b))
        count_a = Counter(seq_a)
        count_b = Counter(seq_b)

        mi = 0.0
        for (a, b), c in joint.items():
            p_ab = c / n
            p_a = count_a[a] / n
            p_b = count_b[b] / n
            if p_a <= 0 or p_b <= 0 or p_ab <= 0:
                continue
            mi += p_ab * math.log(p_ab / (p_a * p_b))

        def _entropy(counts: Counter) -> float:
            h = 0.0
            for c in counts.values():
                p = c / n
                if p > 0:
                    h -= p * math.log(p)
            return h

        h_a = _entropy(count_a)
        h_b = _entropy(count_b)

        denom = h_a + h_b
        if denom <= 0:
            return 0.0
        return float(2.0 * mi / denom)

    @staticmethod
    def _estimate_median_period(
            timestamps: List[datetime],
    ) -> float:
        """估算单个参数的中位数采样周期 (秒)"""
        if len(timestamps) < 2:
            return 0.0
        sorted_ts = sorted(timestamps)
        deltas: List[float] = []
        for i in range(1, len(sorted_ts)):
            delta = (sorted_ts[i] - sorted_ts[i - 1]).total_seconds()
            if delta > 0:
                deltas.append(delta)
        if not deltas:
            return 0.0
        return statistics.median(deltas)

    @staticmethod
    def _build_grid(
            earliest: datetime,
            latest: datetime,
            period_seconds: float,
    ) -> List[datetime]:
        """根据统一周期构建等间距时间网格"""
        if period_seconds <= 0:
            return []
        grid: List[datetime] = []
        current = earliest
        while current <= latest:
            grid.append(current)
            current = current + timedelta(seconds=period_seconds)
        return grid

    @staticmethod
    def _resample_pair(
            timeline_a: List[Tuple[datetime, float]],
            timeline_b: List[Tuple[datetime, float]],
            unified_period: float,
    ) -> Tuple[np.ndarray, List[datetime]]:
        """
        在统一时间网格上对两个参数进行前向填充重采样

        返回观测矩阵 (N, 2) 与有效时间戳列表。
        """
        tv_a = sorted(timeline_a, key=lambda x: x[0])
        tv_b = sorted(timeline_b, key=lambda x: x[0])
        if not tv_a or not tv_b:
            return np.zeros((0, 2)), []

        ts_a = [t for t, _ in tv_a]
        va = [v for _, v in tv_a]
        ts_b = [t for t, _ in tv_b]
        vb = [v for _, v in tv_b]

        earliest = min(ts_a[0], ts_b[0])
        latest = max(ts_a[-1], ts_b[-1])
        grid = JointBicHmmRecognizer._build_grid(earliest, latest, unified_period)
        if not grid:
            return np.zeros((0, 2)), []

        observations: List[List[float]] = []
        valid_times: List[datetime] = []
        cursor_a = 0
        cursor_b = 0

        for grid_t in grid:
            while cursor_a + 1 < len(ts_a) and ts_a[cursor_a + 1] <= grid_t:
                cursor_a += 1
            while cursor_b + 1 < len(ts_b) and ts_b[cursor_b + 1] <= grid_t:
                cursor_b += 1

            row_a: Optional[float] = None
            row_b: Optional[float] = None

            if ts_a[cursor_a] > grid_t:
                if cursor_a + 1 < len(ts_a):
                    delta = (ts_a[cursor_a + 1] - grid_t).total_seconds()
                    if 0 < delta <= unified_period:
                        cursor_a += 1
                        row_a = va[cursor_a]
            elif (grid_t - ts_a[cursor_a]).total_seconds() <= unified_period:
                row_a = va[cursor_a]

            if ts_b[cursor_b] > grid_t:
                if cursor_b + 1 < len(ts_b):
                    delta = (ts_b[cursor_b + 1] - grid_t).total_seconds()
                    if 0 < delta <= unified_period:
                        cursor_b += 1
                        row_b = vb[cursor_b]
            elif (grid_t - ts_b[cursor_b]).total_seconds() <= unified_period:
                row_b = vb[cursor_b]

            if row_a is not None and row_b is not None:
                observations.append([row_a, row_b])
                valid_times.append(grid_t)

        if not observations:
            return np.zeros((0, 2)), []
        return np.array(observations, dtype=float), valid_times

    @staticmethod
    def _remap_states_by_mean_norm(
            observations: np.ndarray,
            raw_states: np.ndarray,
            state_count: int,
    ) -> np.ndarray:
        """按联合均值向量的 L2 范数升序重新映射模态编号"""
        state_norms: Dict[int, float] = {}
        for state_idx in range(state_count):
            mask = raw_states == state_idx
            if mask.any():
                state_norms[state_idx] = float(np.linalg.norm(observations[mask].mean(axis=0)))
            else:
                state_norms[state_idx] = float("inf")

        sorted_states = sorted(state_norms.keys(), key=lambda s: state_norms[s])
        mapping = {raw: new + 1 for new, raw in enumerate(sorted_states)}
        return np.array([mapping[s] for s in raw_states], dtype=int)

    @staticmethod
    def _build_joint_mode_infos(
            observations: np.ndarray,
            remapped_states: np.ndarray,
            state_count: int,
            param_ids: List[int],
    ) -> List[JointModeInfo]:
        """构建按 mode_id 升序的联合模态统计列表 (含各参数贡献)"""
        mode_infos: List[JointModeInfo] = []
        for mode_id in range(1, state_count + 1):
            mask = remapped_states == mode_id
            if not mask.any():
                mode_infos.append(
                    JointModeInfo(
                        mode_id=mode_id,
                        total_count=0,
                        param_contributions=[
                            ParamContribution(
                                param_id=pid,
                                mode_id=mode_id,
                                mean=0.0,
                                std=0.0,
                                count=0,
                            )
                            for pid in param_ids
                        ],
                    )
                )
                continue

            values = observations[mask].astype(float)
            contributions: List[ParamContribution] = []
            for dim_idx, pid in enumerate(param_ids):
                dim_values = values[:, dim_idx]
                contributions.append(
                    ParamContribution(
                        param_id=pid,
                        mode_id=mode_id,
                        mean=float(dim_values.mean()),
                        std=float(dim_values.std()),
                        count=int(dim_values.size),
                    )
                )
            mode_infos.append(
                JointModeInfo(
                    mode_id=mode_id,
                    total_count=int(values.shape[0]),
                    param_contributions=contributions,
                )
            )
        return mode_infos

    @staticmethod
    def _build_normal_mode_summary(
            joint_modes: List[JointModeInfo],
            primary_param_id: int,
            reference_param_id: int,
    ) -> Optional[NormalModeSummary]:
        """
        从联合模态列表中提取"主参数正常状态"摘要

        正常状态取 total_count 最大的联合模态。
        主参数正常值范围: mean ± NORMAL_RANGE_SIGMA_MULTIPLIER * std
        参考参数正常值范围: 同上 (基于同一联合模态的统计)
        """
        # 取 total_count 最大的模态 (排除空模态)
        non_empty = [m for m in joint_modes if m.total_count > 0]
        if not non_empty:
            return None

        normal_mode = max(non_empty, key=lambda m: m.total_count)

        # 在 normal_mode 中查找主参数与参考参数的贡献
        primary_contrib: Optional[ParamContribution] = None
        ref_contrib: Optional[ParamContribution] = None
        for c in normal_mode.param_contributions:
            if c.param_id == primary_param_id:
                primary_contrib = c
            elif c.param_id == reference_param_id:
                ref_contrib = c

        if primary_contrib is None or ref_contrib is None:
            logger.warning(
                "联合模态 %d 中缺少主参数(%d) 或参考参数(%d) 的贡献",
                normal_mode.mode_id, primary_param_id, reference_param_id,
            )
            return None

        # 主参数正常值范围
        p_low = primary_contrib.mean - NORMAL_RANGE_SIGMA_MULTIPLIER * primary_contrib.std
        p_high = primary_contrib.mean + NORMAL_RANGE_SIGMA_MULTIPLIER * primary_contrib.std
        # 参考参数正常值范围
        r_low = ref_contrib.mean - NORMAL_RANGE_SIGMA_MULTIPLIER * ref_contrib.std
        r_high = ref_contrib.mean + NORMAL_RANGE_SIGMA_MULTIPLIER * ref_contrib.std

        return NormalModeSummary(
            normal_mode_id=normal_mode.mode_id,
            primary_param_id=primary_param_id,
            primary_mean=primary_contrib.mean,
            primary_std=primary_contrib.std,
            primary_value_range=[float(p_low), float(p_high)],
            reference_value_ranges={
                reference_param_id: [float(r_low), float(r_high)],
            },
        )

    def _recognize_single(
            self,
            param_id: int,
            param_data: List[BParamData],
    ) -> Optional[List[int]]:
        """
        对单个参数训练单变量 HMM 并返回状态序列

        优先使用构造函数注入的识别器实例 (若存在), 避免重复创建对象。
        """
        try:
            result = self._get_single_recognizer().recognize(param_data)
        except Exception as exc:
            logger.warning("参数 %d 单变量 HMM 训练异常: %s", param_id, exc)
            return None
        if result is None:
            return None
        return [s if s is not None else -1 for s in result.state_sequence]

    @staticmethod
    def _prepare_pair_observations(
            primary_param_id: int,
            reference_param_id: int,
            timeline_primary: List[Tuple[datetime, float]],
            timeline_reference: List[Tuple[datetime, float]],
    ) -> Optional[Tuple[np.ndarray, List[datetime]]]:
        """
        准备联合识别的观测矩阵 (重采样阶段)

        完成: 周期估算 → 最小周期保护 → 统一网格构建 → 前向填充重采样。
        返回 (observations, valid_times); 任一阶段失败则返回 None。

        这是 _recognize_pair 的第一个可独立测试子步骤。
        """
        # 估算各参数采样周期, 取中位数
        period_p = JointBicHmmRecognizer._estimate_median_period(
            [t for t, _ in timeline_primary],
        )
        period_r = JointBicHmmRecognizer._estimate_median_period(
            [t for t, _ in timeline_reference],
        )
        unified_period = statistics.median([period_p, period_r])

        if unified_period <= 0:
            logger.warning(
                "参数对(%d, %d) 无法估算周期",
                primary_param_id, reference_param_id,
            )
            return None
        if unified_period < MIN_RESAMPLE_PERIOD_SECONDS:
            logger.warning(
                "参数对(%d, %d) 周期 %.3fs 过小, 跳过",
                primary_param_id, reference_param_id, unified_period,
            )
            return None

        observations, valid_times = JointBicHmmRecognizer._resample_pair(
            timeline_a=timeline_primary,
            timeline_b=timeline_reference,
            unified_period=unified_period,
        )
        if observations.shape[0] < MIN_SAMPLE_THRESHOLD:
            logger.warning(
                "参数对(%d, %d) 重采样后 %d 样本不足",
                primary_param_id, reference_param_id, observations.shape[0],
            )
            return None
        return observations, valid_times

    @staticmethod
    def _select_best_hmm(
            observations: np.ndarray,
    ) -> Tuple[Optional[GaussianHMM], Optional[int], Dict[int, float]]:
        """
        BIC 遍历候选状态数, 选择最优 HMM 模型 (训练阶段)

        这是 _recognize_pair 的第二个可独立测试子步骤。
        返回 (best_model, best_k, bic_scores)。
        """
        feature_dim = observations.shape[1]
        sample_count = observations.shape[0]

        bic_scores: Dict[int, float] = {}
        best_k: Optional[int] = None
        best_bic: float = float("inf")
        best_model: Optional[GaussianHMM] = None

        for k in range(MIN_STATE_COUNT, MAX_STATE_COUNT + 1):
            model = JointBicHmmRecognizer._train_hmm(observations, k)
            if model is None:
                continue
            log_likelihood = float(model.score(observations))
            if not np.isfinite(log_likelihood):
                continue
            bic = JointBicHmmRecognizer._bic(log_likelihood, k, feature_dim, sample_count)
            bic_scores[k] = bic
            if bic < best_bic:
                best_bic = bic
                best_k = k
                best_model = model

        return best_model, best_k, bic_scores

    @staticmethod
    def _ensure_fallback_model(
            observations: np.ndarray,
            best_model: Optional[GaussianHMM],
            best_k: Optional[int],
            bic_scores: Dict[int, float],
    ) -> Tuple[Optional[GaussianHMM], Optional[int], Dict[int, float]]:
        """
        兜底处理 —— 若所有候选 k 训练失败, 使用默认 k=3 重训一次。

        这是 _recognize_pair 的第三个可独立测试子步骤。
        """
        if best_model is not None and best_k is not None:
            return best_model, best_k, bic_scores

        logger.warning(
            "联合 HMM 全部候选失败, 兜底使用 k=%d 重训",
            DEFAULT_FALLBACK_STATE_COUNT,
        )
        fallback_k = DEFAULT_FALLBACK_STATE_COUNT
        fallback_model = JointBicHmmRecognizer._train_hmm(observations, fallback_k)
        if fallback_model is None:
            logger.error("兜底 k=%d 训练仍然失败", fallback_k)
            return None, None, bic_scores
        bic_scores[fallback_k] = float("nan")
        return fallback_model, fallback_k, bic_scores

    def _recognize_pair(
            self,
            primary_param_id: int,
            reference_param_id: int,
            timeline_primary: List[Tuple[datetime, float]],
            timeline_reference: List[Tuple[datetime, float]],
            nmi_score: float,
    ) -> Optional[JointModeRecognitionResult]:
        """
        对已通过 NMI 阈值筛选的参数对, 运行多变量 BIC+HMM 联合识别

        编排流程:
          1. _prepare_pair_observations: 重采样到统一网格
          2. _select_best_hmm: BIC 选最优 k
          3. _ensure_fallback_model: 兜底
          4. Viterbi 解码 + 重映射
          5. 构建联合模态统计 + 正常状态摘要
        """
        param_ids = [primary_param_id, reference_param_id]

        # 1. 重采样
        prepared = self._prepare_pair_observations(
            primary_param_id=primary_param_id,
            reference_param_id=reference_param_id,
            timeline_primary=timeline_primary,
            timeline_reference=timeline_reference,
        )
        if prepared is None:
            return None
        observations, valid_times = prepared
        sample_count = observations.shape[0]

        # 2. BIC 选最优
        best_model, best_k, bic_scores = self._select_best_hmm(observations)

        # 3. 兜底
        best_model, best_k, bic_scores = self._ensure_fallback_model(
            observations, best_model, best_k, bic_scores,
        )
        if best_model is None or best_k is None:
            return None

        # 4. Viterbi 解码 + 重映射
        raw_states = best_model.predict(observations)
        remapped_states = self._remap_states_by_mean_norm(
            observations, raw_states, best_k,
        )

        # 5. 联合模态统计
        joint_modes = self._build_joint_mode_infos(
            observations, remapped_states, best_k, param_ids,
        )

        # 6. 主参数正常状态摘要
        normal_mode_summary = self._build_normal_mode_summary(
            joint_modes=joint_modes,
            primary_param_id=primary_param_id,
            reference_param_id=reference_param_id,
        )
        if normal_mode_summary is None:
            logger.warning(
                "参数对(%d, %d) 无法构建正常状态摘要",
                primary_param_id, reference_param_id,
            )
            return None

        return JointModeRecognitionResult(
            pair_key=f"{min(primary_param_id, reference_param_id)}-{max(primary_param_id, reference_param_id)}",
            primary_param_id=primary_param_id,
            reference_param_id=reference_param_id,
            nmi_score=nmi_score,
            optimal_state_count=best_k,
            bic_scores=bic_scores,
            joint_modes=joint_modes,
            state_sequence=[int(s) for s in remapped_states],
            satellite_times=[t.isoformat() for t in valid_times],
            aligned_sample_count=sample_count,
            normal_mode_summary=normal_mode_summary,
        )

    def recognize(
            self,
            request: JointModeRecognitionRequest,
    ) -> Dict[str, JointModeRecognitionResult]:
        """
        对请求体执行成对自动检测 + 联合 BIC+HMM 模态识别

        流程:
          1. 从 param_data 中归集 primary_param_ids + reference_param_ids 各参数的时间序列
          2. 对每个候选参数训练单变量 HMM, 解码状态序列
          3. 对每个 (primary, reference) 对计算 NMI
          4. 对 NMI >= PAIR_NMI_THRESHOLD 的对执行联合 BIC+HMM 识别
          5. 为每个成功的对生成"主参数正常状态"摘要

        Returns:
            Dict[str, JointModeRecognitionResult], 键为 "min_id-max_id"
            仅包含 NMI 通过阈值且联合识别成功的参数对。
        """
        # 1. 合并候选集, 归集时间序列
        all_candidate_ids = set(request.primary_param_ids) | set(request.reference_param_ids)
        param_timeline: Dict[int, List[Tuple[datetime, float]]] = {pid: [] for pid in all_candidate_ids}
        for dp in request.param_data:
            if dp.param_id in param_timeline:
                if dp.satellite_time is None or dp.param_value is None:
                    continue
                param_timeline[dp.param_id].append((dp.satellite_time, dp.param_value))

        # 2. 对每个候选参数训练单变量 HMM
        single_state_seqs: Dict[int, List[int]] = {}
        for pid in all_candidate_ids:
            param_data_points: List[BParamData] = [
                dp for dp in request.param_data if dp.param_id == pid
            ]
            seq = self._recognize_single(pid, param_data_points)
            if seq is not None and len(seq) > 0:
                single_state_seqs[pid] = seq

        # 3. 对每个 (primary, reference) 对计算 NMI
        related_pairs: List[Tuple[int, int, float]] = []
        for primary_id in request.primary_param_ids:
            for reference_id in request.reference_param_ids:
                if primary_id == reference_id:
                    # 主参考不能为同一参数
                    continue
                if primary_id not in single_state_seqs:
                    logger.debug("主参数 %d 单变量 HMM 不可用, 跳过", primary_id)
                    continue
                if reference_id not in single_state_seqs:
                    logger.debug("参考参数 %d 单变量 HMM 不可用, 跳过", reference_id)
                    continue
                seq_p = single_state_seqs[primary_id]
                seq_r = single_state_seqs[reference_id]
                min_len = min(len(seq_p), len(seq_r))
                if min_len == 0:
                    continue
                nmi = self._compute_nmi(seq_p[:min_len], seq_r[:min_len])
                if nmi >= PAIR_NMI_THRESHOLD:
                    related_pairs.append((primary_id, reference_id, nmi))
                    logger.info(
                        "参数对(%d→%d) NMI=%.3f 通过阈值, 进入联合识别",
                        primary_id, reference_id, nmi,
                    )
                else:
                    logger.debug(
                        "参数对(%d→%d) NMI=%.3f 未通过阈值, 跳过",
                        primary_id, reference_id, nmi,
                    )

        # 4. 对每对通过的参数执行联合识别
        results: Dict[str, JointModeRecognitionResult] = {}
        for primary_id, reference_id, nmi in related_pairs:
            try:
                pair_result = self._recognize_pair(
                    primary_param_id=primary_id,
                    reference_param_id=reference_id,
                    timeline_primary=param_timeline[primary_id],
                    timeline_reference=param_timeline[reference_id],
                    nmi_score=nmi,
                )
                if pair_result is not None:
                    results[pair_result.pair_key] = pair_result
            except Exception as exc:
                logger.error(
                    "参数对(%d→%d) 联合识别异常: %s",
                    primary_id, reference_id, exc, exc_info=True,
                )
                continue

        return results