"""
基于tigramite的因果发现服务
使用PCMCI算法进行时间序列参数因果关系分析
"""

import os
import uuid
import warnings
from datetime import datetime
from typing import List, Optional, Tuple

import numpy as np
import pandas as pd
from sqlmodel import Session, select
from statsmodels.tsa.stattools import adfuller, kpss
from statsmodels.stats.multitest import multipletests
from sklearn.preprocessing import StandardScaler
from statsmodels.tsa.stattools import acf
from scipy.stats import linregress

warnings.filterwarnings('ignore')

# tigramite相关导入
from tigramite import data_processing as pp
from tigramite.jpcmciplus import PCMCI

# 分别导入独立性检验方法
from tigramite.independence_tests.parcorr import ParCorr
from tigramite.independence_tests.gpdc import GPDC
from tigramite.independence_tests.cmiknn import CMIknn
from tigramite.independence_tests.cmisymb import CMIsymb

from models.b_param import BParam
from schemas.causal_discovery import (
    CausalDiscoveryRequest,
    CausalDiscoveryResponse,
    CausalRelationship,
    DataQualityReport,
    CausalGraph,
    RelationshipType
)


class CausalDiscoveryService:
    """基于tigramite的因果发现服务类"""

    def __init__(self, session: Session):
        self.session = session
        self.output_dir = "outputs/causal_discovery"
        self._ensure_output_dir()

    def _ensure_output_dir(self):
        """确保输出目录存在"""
        os.makedirs(self.output_dir, exist_ok=True)

    def discover_causal_relationships_with_data(self, request: CausalDiscoveryRequest,
                                                data_df: pd.DataFrame) -> CausalDiscoveryResponse:
        """
        使用提供的真实数据执行因果发现分析
        
        Args:
            request: 因果发现请求
            data_df: 准备好的真实数据DataFrame
            
        Returns:
            CausalDiscoveryResponse: 分析结果
        """
        analysis_id = str(uuid.uuid4())

        try:
            # 1. 获取参数定义
            parameters = self._get_parameters(request.satellite_id, request.parameter_codes)
            if not parameters:
                raise ValueError(f"未找到卫星ID {request.satellite_id} 的参数定义")

            # 2. 验证数据
            if data_df is None or len(data_df) < request.min_data_points:
                raise ValueError(f"数据不足，需要至少 {request.min_data_points} 个数据点")

            # 3. 数据预处理
            processed_data, data_quality, filtered_columns = self._preprocess_data(data_df)
            if processed_data is None:
                raise ValueError("数据预处理失败")

            # 4. 执行tigramite因果发现
            # 根据过滤后的列名，筛选出对应的参数对象，确保数据与参数列表完全匹配
            filtered_parameters = [p for p in parameters if p.para_code in filtered_columns]
            # 确保参数顺序与数据矩阵列顺序一致
            param_order_map = {code: i for i, code in enumerate(filtered_columns)}
            filtered_parameters.sort(key=lambda p: param_order_map[p.para_code])
            
            # 验证数据与参数列表的一致性
            print(f"数据矩阵形状: {processed_data.shape}")
            print(f"过滤后参数数量: {len(filtered_parameters)}")
            print(f"过滤后列名数量: {len(filtered_columns)}")
            if len(filtered_parameters) != len(filtered_columns):
                raise ValueError(f"参数数量({len(filtered_parameters)})与列名数量({len(filtered_columns)})不匹配！")
            
            relationships, graph_image_path = self._run_tigramite_analysis(
                processed_data,
                filtered_parameters,
                request,
                analysis_id
            )

            # 5. 诊断分析结果
            diagnostics = self.diagnose_results(relationships)
            print(f"分析诊断结果: {diagnostics}")
            
            # 6. 生成分析摘要
            # 使用实际参与分析的参数列表，确保摘要精确性
            analysis_summary = self._generate_analysis_summary(
                relationships,
                filtered_parameters,
                data_quality,
                diagnostics
            )

            # 6. 构建响应
            response = CausalDiscoveryResponse(
                analysis_id=analysis_id,
                satellite_id=request.satellite_id,
                analyzed_parameters=[p.para_code for p in parameters],
                relationships=relationships,
                graph_image_path=None,
                analysis_summary=analysis_summary,
                data_quality_score=data_quality.overall_score,
                analysis_time=datetime.now(),
                algorithm_used="PCMCI",
                total_data_points=len(processed_data),
                max_lag_used=request.max_lag or 5,
                independence_test_used="parcorr"
            )

            return response

        except Exception as e:
            # 返回错误响应
            return CausalDiscoveryResponse(
                analysis_id=analysis_id,
                satellite_id=request.satellite_id,
                analyzed_parameters=[],
                relationships=[],
                graph_image_path=None,
                analysis_summary=f"分析失败: {str(e)}",
                data_quality_score=0.0,
                analysis_time=datetime.now(),
                algorithm_used="PCMCI",
                total_data_points=0,
                max_lag_used=0,
                independence_test_used="parcorr"
            )

    def _get_parameters(self, satellite_id: int, parameter_codes: Optional[List[str]] = None) -> List[BParam]:
        """获取要分析的参数定义"""
        if parameter_codes:
            statement = select(BParam).where(
                BParam.satellite_id == satellite_id,
                BParam.para_code.in_(parameter_codes)
            )
        else:
            statement = select(BParam).where(BParam.satellite_id == satellite_id)

        result = self.session.exec(statement)
        return list(result.all())

    def _preprocess_data(self, data_df: pd.DataFrame) -> Tuple[Optional[np.ndarray], DataQualityReport]:
        """
        改进的数据预处理，避免引入虚假相关性
        
        Args:
            data_df: 原始数据DataFrame
            
        Returns:
            预处理后的数据矩阵和数据质量报告
        """
        # 1. 保守的异常值处理，避免过度清洗
        data_clean = data_df.replace([np.inf, -np.inf], np.nan)
        
        print(f"数据清洗后行数: {len(data_clean)} (原始: {len(data_df)})")
        print(f"缺失值数量: {data_clean.isnull().sum().sum()}")
        
        # 检查缺失率，选择处理策略
        missing_ratio = data_clean.isnull().sum().sum() / (len(data_clean) * len(data_clean.columns))
        print(f"总体缺失率: {missing_ratio:.2%}")
        
        if missing_ratio < 0.05:
            fill_strategy = "tigramite_masking"
            print("缺失率较低，保留缺失值让tigramite处理...")
        elif missing_ratio < 0.20:
            fill_strategy = "interpolation"
            print("缺失率中等，将使用插值填充...")
        else:
            fill_strategy = "interpolation"
            print("警告：缺失值过多，将使用插值填充，但结果可能不可靠...")

        # 2. 移除常数列和低变化列
        print("移除常数列和低变化列...")
        constant_cols = []
        low_variance_cols = []

        for col in data_clean.columns:
            if col == 'timestamp':
                continue

            # 获取非NaN数据
            col_data = data_clean[col].dropna()
            if len(col_data) == 0:
                constant_cols.append(col)
                continue
                
            col_std = col_data.std()
            col_mean = abs(col_data.mean())

            # 标准差为0或接近0的列（完全常数）
            if col_std == 0 or col_std < 1e-10:
                constant_cols.append(col)
                print(f"发现常数列: {col} (std={col_std:.10f})")
            # 变异系数小于0.005的列（变化很小，但需要检查绝对变化范围）
            elif col_mean > 0 and col_std / col_mean < 0.005:
                # 检查绝对变化范围，如果变化范围相对较大则保留（高精度传感器保护）
                data_range = col_data.max() - col_data.min()
                if data_range < abs(col_mean) * 0.001:  # 只有在绝对变化也很小时才删除
                    low_variance_cols.append(col)
                    print(f"发现低变化列: {col} (变异系数={col_std/col_mean:.6f}, 绝对范围={data_range:.6f})")
                else:
                    print(f"保留高精度传感器: {col} (变异系数={col_std/col_mean:.6f}, 绝对范围={data_range:.6f})")
            # 对于遥测数据，增加额外的检查：即使变异系数小，但如果数据范围大，仍保留
            elif col_mean > 0 and col_std / col_mean < 0.01:
                # 检查数据范围，如果范围较大则保留（可能是高精度传感器）
                data_range = col_data.max() - col_data.min()
                if data_range < col_mean * 0.1:  # 范围相对于均值很小才删除
                    low_variance_cols.append(col)
                    print(f"发现低变化列: {col} (变异系数={col_std/col_mean:.6f}, 相对范围={data_range/col_mean:.6f})")
                else:
                    print(f"保留中等精度传感器: {col} (变异系数={col_std/col_mean:.6f}, 相对范围={data_range/col_mean:.6f})")

        cols_to_remove = constant_cols + low_variance_cols

        if constant_cols:
            print(f"发现 {len(constant_cols)} 个常数列: {constant_cols[:10]}{'...' if len(constant_cols) > 10 else ''}")
        if low_variance_cols:
            print(
                f"发现 {len(low_variance_cols)} 个低变化列: {low_variance_cols[:10]}{'...' if len(low_variance_cols) > 10 else ''}")

        if cols_to_remove:
            data_clean = data_clean.drop(columns=cols_to_remove)
            print(f"移除 {len(cols_to_remove)} 个列后形状: {data_clean.shape}")
            

        # 3. 检查剩余列数
        numeric_columns = data_clean.select_dtypes(include=[np.number]).columns.tolist()
        if 'timestamp' in numeric_columns:
            numeric_columns.remove('timestamp')

        if len(numeric_columns) < 2:
            print("错误: 预处理后参数数量不足，无法进行因果发现")
            return None, self._assess_data_quality(data_df, 0, 0)

        # 4. 更严格的平稳性检验和处理
        print("开始严格的平稳性检验和处理...")
        stationary_processed = data_clean[numeric_columns].copy()
        non_stationary_count = 0
        
        # 在平稳性检验前，再次检查常数列
        print("平稳性检验前，再次检查常数列...")
        final_constant_cols = []
        for col in numeric_columns:
            col_data = stationary_processed[col].dropna()
            if len(col_data) == 0:
                final_constant_cols.append(col)
                continue
            col_std = col_data.std()
            if col_std == 0 or col_std < 1e-10:
                final_constant_cols.append(col)
                print(f"平稳性检验前发现常数列: {col} (std={col_std:.10f})")
        
        if final_constant_cols:
            print(f"平稳性检验前移除 {len(final_constant_cols)} 个常数列: {final_constant_cols}")
            stationary_processed = stationary_processed.drop(columns=final_constant_cols)
            numeric_columns = [col for col in numeric_columns if col not in final_constant_cols]
            print(f"移除常数列后形状: {stationary_processed.shape}")
            
        
        for col in numeric_columns:
            # 获取非空数据
            series = data_clean[col].dropna()
            if len(series) < 20:  # 提高最小数据点要求
                print(f"参数 '{col}' 数据点不足({len(series)} < 20)，跳过")
                continue
                
            # 更严格的平稳性检验：ADF + KPSS，支持多阶差分
            try:
                max_diff = 1  # 减少最大差分阶数，避免过度处理
                is_stationary = False
                diff_order = 0
                
                for d in range(max_diff + 1):
                    # 渐进式阈值策略：根据差分阶数调整阈值
                    if d == 0:
                        # 原始序列：使用标准阈值
                        adf_threshold = 0.05
                        kpss_threshold = 0.05
                    else:
                        # 差分序列：使用更宽松的阈值
                        adf_threshold = 0.10
                        kpss_threshold = 0.10
                    
                    # ADF检验：p-value <= 阈值 认为序列平稳
                    adf_result = adfuller(series)
                    adf_p_value = adf_result[1]
                    
                    # KPSS检验：p-value > 阈值 认为序列平稳
                    # 基于数据特征而非长度选择回归模型
                    try:
                        # 首先检测是否有明显趋势
                        time_index = np.arange(len(series))
                        slope, _, _, p_trend, _ = linregress(time_index, series)
                        
                        # 判断是否有显著趋势：p值<0.05且斜率相对于标准差足够大
                        has_trend = p_trend < 0.05 and abs(slope) > series.std() * 0.01
                        
                        if has_trend:
                            # 有显著趋势，使用趋势+常数回归
                            print(f"参数 '{col}' 检测到显著趋势 (斜率={slope:.6f}, p值={p_trend:.4f})，使用'ct'回归")
                            try:
                                kpss_result = kpss(series, regression='ct')
                            except:
                                # 如果趋势回归失败，回退到常数回归
                                print(f"参数 '{col}' 'ct'回归失败，回退到'c'回归")
                                kpss_result = kpss(series, regression='c')
                        else:
                            # 无显著趋势，使用常数回归
                            print(f"参数 '{col}' 无显著趋势 (斜率={slope:.6f}, p值={p_trend:.4f})，使用'c'回归")
                            kpss_result = kpss(series, regression='c')
                        
                        kpss_p_value = kpss_result[1]
                    except:
                        kpss_p_value = 1.0  # 如果KPSS失败，假设平稳
                    
                    # 两个检验都通过才认为平稳
                    if adf_p_value <= adf_threshold and kpss_p_value > kpss_threshold:
                        is_stationary = True
                        diff_order = d
                        print(f"参数 '{col}' 在 {d} 阶差分后平稳 (ADF p={adf_p_value:.4f}, KPSS p={kpss_p_value:.4f})")
                        break
                    elif d < max_diff:
                        print(f"参数 '{col}' 非平稳 (ADF p={adf_p_value:.4f}, KPSS p={kpss_p_value:.4f})，尝试 {d + 1} 阶差分...")
                        series = series.diff().dropna()
                        if len(series) < 10:  # 差分后数据太少
                            break
                    else:
                        print(f"参数 '{col}' 即使 {max_diff} 阶差分仍非平稳，保持原值")
                
                # 根据差分阶数处理数据
                if not is_stationary and diff_order == 0:
                    # 非平稳但未处理，保持原值
                    pass
                elif diff_order > 0:
                    # 进行了差分处理
                    stationary_processed[col] = data_clean[col].diff(diff_order)
                    non_stationary_count += 1
                    
            except Exception as e:
                print(f"参数 '{col}' 平稳性检验失败: {e}，保持原值")
                continue
        
        print(f"共处理了 {non_stationary_count} 个非平稳参数")
        
        # 根据选择的策略处理差分后的缺失值
        if non_stationary_count > 0:
            print("差分后处理NaN值...")
            if fill_strategy == "tigramite_masking":
                # 保留NaN让tigramite处理
                print(f"保留 {stationary_processed.isnull().sum().sum()} 个NaN值供tigramite处理")
            else:
                # 使用插值填充
                print("使用线性插值填充缺失值...")
                stationary_processed = stationary_processed.interpolate(
                    method='linear', 
                    limit_direction='both',
                    limit=5  # 最多插值5个连续缺失值
                )
                # 只删除插值后仍存在的缺失（首尾）
                stationary_processed = stationary_processed.dropna()
                print(f"插值后数据形状: {stationary_processed.shape}")
        else:
            # 没有差分，根据策略处理原始缺失值
            if fill_strategy == "interpolation":
                print("使用线性插值填充原始缺失值...")
                stationary_processed = stationary_processed.interpolate(
                    method='linear', 
                    limit_direction='both',
                    limit=5
                ).dropna()
                print(f"插值后数据形状: {stationary_processed.shape}")
            else:
                print(f"保留 {stationary_processed.isnull().sum().sum()} 个NaN值供tigramite处理")
        
        # 5. 使用更稳健的标准化方法，避免RobustScaler
        print("使用z-score标准化，避免引入虚假相关性...")
        
        # 检查标准差，避免除零（跳过NaN值）
        std_values = stationary_processed.std(skipna=True)
        zero_std_cols = std_values[std_values == 0].index.tolist()
        if zero_std_cols:
            print(f"标准化前发现标准差为0的列: {zero_std_cols}")
            stationary_processed = stationary_processed.drop(columns=zero_std_cols)
            # 更新numeric_columns，移除被删除的列
            numeric_columns = [col for col in numeric_columns if col not in zero_std_cols]
            print(f"移除零标准差列后形状: {stationary_processed.shape}")
        
        # 使用sklearn的StandardScaler进行内存优化的标准化
        if fill_strategy == "tigramite_masking":
            # 保留NaN，使用skipna=True进行标准化
            data_normalized = (stationary_processed - stationary_processed.mean(skipna=True)) / (stationary_processed.std(skipna=True) + 1e-8)
            print("标准化时保留NaN值供tigramite处理")
        else:
            # 插值后没有NaN，使用sklearn进行高效标准化
            scaler = StandardScaler()
            data_normalized = scaler.fit_transform(stationary_processed)
            print("使用sklearn StandardScaler进行内存优化标准化")
        
        # 6. 检查数据质量
        if np.any(np.isnan(data_normalized)) or np.any(np.isinf(data_normalized)):
            print("警告: 标准化后仍有NaN或无穷值，使用min-max标准化")
            data_min = np.min(stationary_processed.values, axis=0, keepdims=True)
            data_max = np.max(stationary_processed.values, axis=0, keepdims=True)
            data_range = data_max - data_min
            data_range[data_range == 0] = 1  # 避免除零
            data_normalized = (stationary_processed.values - data_min) / data_range

        # 7. 不添加人工噪声，让算法处理奇异性问题
        # 移除噪声添加，避免掩盖真实关系
        data_scaled = data_normalized

        print(f"最终数据矩阵形状: {data_scaled.shape}")
        print(
            f"最终数据统计: 均值范围=[{np.min(np.mean(data_scaled, axis=0)):.6f}, {np.max(np.mean(data_scaled, axis=0)):.6f}]")
        print(
            f"最终数据统计: 标准差范围=[{np.min(np.std(data_scaled, axis=0)):.6f}, {np.max(np.std(data_scaled, axis=0)):.6f}]")
        

        # 8. 评估数据质量
        data_quality = self._assess_data_quality(stationary_processed, non_stationary_count, len(numeric_columns))

        # 返回处理后的数据、质量报告和最终的列名列表
        # 使用stationary_processed.columns.tolist()确保与数据矩阵完全一致
        return data_scaled, data_quality, stationary_processed.columns.tolist()

    def _calculate_confidence(self, p_value: float, correlation: float, sample_size: int = 100) -> float:
        """
        优化后的置信度计算函数
        - 根据样本量调整相关系数阈值
        - 使用乘法模型结合统计显著性与效应大小
        - 智能处理高相关性，避免误杀真实关系
        """
        # 步骤1: 根据p值确定基础置信度 (p_base_confidence)
        if p_value <= 1e-6:  # 涵盖了精确的0.0以及极小值
            p_base_confidence = 0.95  # 非常高的基础置信度
        elif p_value <= 0.001:
            p_base_confidence = 0.90
        elif p_value <= 0.01:
            p_base_confidence = 0.80
        elif p_value <= 0.05:
            p_base_confidence = 0.70
        else:
            return 0.0  # 如果p值不显著，则关系不可信，置信度为0

        # 步骤2: 根据样本量调整相关系数阈值（统计功效考虑）
        min_corr_threshold = 2.0 / np.sqrt(sample_size)  # 统计功效考虑
        effect_size = abs(correlation)
        
        # 如果相关系数低于统计功效阈值，降低置信度
        if effect_size < min_corr_threshold:
            p_base_confidence *= 0.5  # 降低基础置信度
        
        # 步骤3: 智能处理高相关性（样本量相关的阈值）
        # 完美相关性检测改为样本量相关的阈值
        suspect_threshold = 1 - 1.0 / sample_size
        
        if effect_size > suspect_threshold:
            # 使用渐进惩罚而非突然降级
            penalty = (effect_size - suspect_threshold) / (1 - suspect_threshold)
            effect_confidence = 0.85 - penalty * 0.35  # 渐进降低，从0.85到0.5
            print(f"警告: 发现可疑的完美相关性 (corr={correlation:.4f}, 阈值={suspect_threshold:.4f})，渐进降低置信度到{effect_confidence:.3f}")
        elif effect_size > 0.95:
            # 极高相关性：可能是真实的高相关关系（如冗余传感器）
            effect_confidence = 0.85 + (effect_size - 0.95) * 0.1  # 0.85-0.90之间
        elif effect_size > 0.8:
            # 高相关性：强相关关系
            effect_confidence = 0.7 + (effect_size - 0.8) * 0.75  # 0.7-0.85之间
        else:
            # 中等及以下相关性：使用线性映射
            effect_confidence = effect_size

        # 步骤4: 结合基础置信度和效应大小（乘法模型）
        total_confidence = p_base_confidence * effect_confidence

        # 步骤5: 样本大小调整（大样本更可信）
        if sample_size > 1000:
            sample_adjustment = 1.05  # 大样本略微提升置信度
        elif sample_size > 500:
            sample_adjustment = 1.02
        else:
            sample_adjustment = 1.0
        
        total_confidence *= sample_adjustment

        # 返回最终置信度，确保在 [0, 0.95] 区间内
        return max(0.0, min(0.95, total_confidence))

    def _enhanced_statistical_validation(self, p_value: float, correlation: float, 
                                       source_code: str, target_code: str, 
                                       total_tests: int = 1) -> bool:
        """
        增强的统计验证，减少虚假正例（使用Bonferroni校正）
        """
        # 1. 保留p值的基础筛选
        # 使用Bonferroni校正后的alpha值，但使其不过于严苛
        adjusted_alpha = 0.05 / max(1, min(total_tests, 100))
        if p_value > adjusted_alpha:
            return False
        
        # 2. 保留相关系数强度的筛选
        if abs(correlation) < 0.3:  # 至少是中等强度关系
            return False
        
        # 3. [已移除] 不再因为p_value == 0.0而直接返回False
        # if p_value == 0.0:
        #     return False
        
        # 4. 检查并拒绝过于完美的相关性，这通常是数据问题的标志
        if abs(correlation) > 0.999:
            print(f"警告: 发现可疑的完美相关性 (corr={correlation:.4f})，位于 {source_code} 和 {target_code} 之间。该关系被丢弃。")
            return False
        
        return True

    def _enhanced_statistical_validation_fdr(self, p_value: float, correlation: float, 
                                           source_code: str, target_code: str, 
                                           sample_size: int = 100) -> bool:
        """
        基于FDR校正的增强统计验证，减少虚假正例但避免过度保守
        
        注意：此方法假设p值已经通过FDR校正，因此不再进行多重比较校正
        """
        # 1. 基础p值筛选（FDR校正已在外部完成）
        if p_value > 0.05:  # 使用标准alpha水平，因为FDR已经控制了多重比较
            return False
        
        # 2. 根据样本量调整相关系数阈值（统计功效考虑）
        min_corr_threshold = 2.0 / np.sqrt(sample_size)
        if abs(correlation) < min_corr_threshold:
            return False  # 相关系数低于统计功效阈值
        
        # 3. 检查并拒绝过于完美的相关性（样本量相关的阈值）
        suspect_threshold = 1 - 1.0 / sample_size
        if abs(correlation) > suspect_threshold:
            print(f"警告: 发现可疑的完美相关性 (corr={correlation:.4f}, 阈值={suspect_threshold:.4f})，位于 {source_code} 和 {target_code} 之间。该关系被丢弃。")
            return False
        
        return True

    def _determine_significant_lags(self, series: pd.Series, max_lag: int = 10, alpha: float = 0.05) -> List[int]:
        """
        使用统计显著性确定重要滞后期
        
        Args:
            series: 时间序列数据
            max_lag: 最大滞后期
            alpha: 显著性水平
            
        Returns:
            显著滞后期列表
        """
        try:
            acf_result, confint = acf(series, nlags=max_lag, alpha=alpha, fft=True)
            
            # 计算置信区间宽度
            ci_width = confint[:, 1] - confint[:, 0]
            
            # 找到超出置信区间的滞后期
            significant_lags = []
            for i in range(1, len(acf_result)):
                if abs(acf_result[i]) > ci_width[i] / 2:
                    significant_lags.append(i)
            
            return significant_lags
        except:
            return []

    def _determine_optimal_lag(self, data: pd.DataFrame, max_test_lag: int = 10) -> int:
        """
        基于时间序列自相关特性确定最优lag
        
        Args:
            data: 时间序列数据
            max_test_lag: 最大测试滞后期
            
        Returns:
            最优滞后期
        """
        autocorrs = []
        
        for col in data.columns:
            series = data[col].dropna()
            if len(series) > max_test_lag * 2:
                try:
                    # 使用统计显著性确定重要滞后期
                    significant_lags = self._determine_significant_lags(series, max_test_lag)
                    if len(significant_lags) > 0:
                        autocorrs.append(max(significant_lags))
                        print(f"参数 '{col}' 显著滞后期: {significant_lags}")
                except:
                    continue
        
        if autocorrs:
            optimal_lag = int(np.median(autocorrs))
            print(f"基于统计显著性自相关分析确定最优滞后期: {optimal_lag}")
            return min(optimal_lag, 10)  # 限制最大值为10
        else:
            print("无法确定最优滞后期，使用默认值5")
            return 5

    def _assess_causal_direction_confidence(self, lag: int, correlation: float, p_value: float) -> float:
        """
        评估因果方向的置信度
        
        Args:
            lag: 时间滞后
            correlation: 相关系数
            p_value: p值
            
        Returns:
            方向置信度
        """
        direction_confidence = 0.5  # 基础置信度
        
        if lag > 0:  # 有时间延迟支持因果推断
            direction_confidence += 0.3
        if abs(correlation) > 0.5:  # 强相关支持
            direction_confidence += 0.2
        if p_value < 0.01:  # 高显著性支持
            direction_confidence += 0.1
            
        return min(direction_confidence, 0.95)

    def diagnose_results(self, relationships: List[CausalRelationship]) -> dict:
        """
        诊断分析结果的可信度
        
        Args:
            relationships: 因果关系列表
            
        Returns:
            诊断结果字典
        """
        diagnostics = {
            "total_relationships": len(relationships),
            "zero_p_values": len([r for r in relationships if r.p_value == 0.0]),
            "high_correlations": len([r for r in relationships if abs(r.correlation) > 0.8]),
            "perfect_correlations": len([r for r in relationships if abs(r.correlation) > 0.99]),
            "low_p_values": len([r for r in relationships if r.p_value < 0.001]),
            "statistical_warnings": [],
            "suspicious_patterns": []
        }
        
        # 统计警告 - 调整阈值
        if diagnostics["zero_p_values"] > len(relationships) * 0.5:
            diagnostics["statistical_warnings"].append("过多的零p值，可能存在过拟合或算法问题")
        
        if diagnostics["perfect_correlations"] > 0:
            diagnostics["statistical_warnings"].append("发现完美相关性，可能存在数据问题")
        
        if diagnostics["high_correlations"] > len(relationships) * 0.9:
            diagnostics["statistical_warnings"].append("过多的强相关性，可能存在虚假关系")
        
        # 检查可疑模式
        if len(relationships) > 0:
            p_values = [r.p_value for r in relationships]
            correlations = [abs(r.correlation) for r in relationships]
            
            # 检查p值分布
            if all(p == p_values[0] for p in p_values):
                diagnostics["suspicious_patterns"].append("所有p值相同，可能存在计算错误")
            
            # 检查相关系数分布
            if all(c == correlations[0] for c in correlations):
                diagnostics["suspicious_patterns"].append("所有相关系数相同，可能存在计算错误")
        
        return diagnostics

    def _assess_data_quality(self, df: pd.DataFrame, non_stationary_count: int = 0, total_columns: int = 0) -> DataQualityReport:
        """评估数据质量"""
        total_points = len(df)

        # 计算缺失值比例（现在有缺失值是正常的）
        missing_ratio = df.isnull().sum().sum() / (total_points * len(df.columns))
        print(f"数据缺失率: {missing_ratio:.2%}")

        # 计算异常值比例（使用IQR方法）
        outlier_ratio = 0
        numeric_cols = df.select_dtypes(include=[np.number]).columns
        for col in numeric_cols:
            Q1 = df[col].quantile(0.25)
            Q3 = df[col].quantile(0.75)
            IQR = Q3 - Q1
            outliers = ((df[col] < (Q1 - 1.5 * IQR)) | (df[col] > (Q3 + 1.5 * IQR))).sum()
            outlier_ratio += outliers
        outlier_ratio = outlier_ratio / (total_points * len(numeric_cols)) if len(numeric_cols) > 0 else 0

        # 时间一致性评分（检查时间间隔是否一致）
        if 'timestamp' in df.columns:
            time_diffs = df['timestamp'].diff().dt.total_seconds()
            time_consistency = 1.0 - (time_diffs.std() / time_diffs.mean()) if time_diffs.mean() > 0 else 0.0
        else:
            time_consistency = 1.0

        # 数值范围有效性评分
        value_range_validity = 1.0  # 简化实现

        # 平稳性评分（基于实际处理结果）
        if total_columns > 0:
            stationary_ratio = (total_columns - non_stationary_count) / total_columns
            # 如果所有参数都是平稳的，得满分；如果有非平稳参数但已处理，给较高分
            if non_stationary_count == 0:
                stationarity_score = 1.0  # 所有参数都是平稳的
            else:
                stationarity_score = 0.7 + stationary_ratio * 0.3  # 已处理非平稳参数，给0.7-1.0分
        else:
            stationarity_score = 0.5  # 无法评估时的默认值
        
        print(f"平稳性评分: {stationarity_score:.2f} (平稳参数: {total_columns - non_stationary_count}/{total_columns}, 非平稳已处理: {non_stationary_count})")

        # 总体质量评分（调整权重，缺失值现在不是严重问题）
        overall_score = (1 - missing_ratio * 0.5) * 0.2 + (
                    1 - outlier_ratio) * 0.3 + time_consistency * 0.2 + value_range_validity * 0.2 + stationarity_score * 0.1

        return DataQualityReport(
            total_points=total_points,
            missing_ratio=missing_ratio,
            outlier_ratio=outlier_ratio,
            time_consistency=time_consistency,
            value_range_validity=value_range_validity,
            overall_score=overall_score,
            stationarity_score=stationarity_score
        )

    def _run_tigramite_analysis(self, data_matrix: np.ndarray, parameters: List[BParam],
                                request: CausalDiscoveryRequest, analysis_id: str) -> Tuple[
        List[CausalRelationship], Optional[str]]:
        """
        使用tigramite PCMCIplus执行因果发现分析
        
        Args:
            data_matrix: 预处理后的数据矩阵
            parameters: 参数列表
            request: 分析请求
            analysis_id: 分析ID
            
        Returns:
            关系列表和图路径
        """
        try:
            # 1. 准备tigramite数据格式
            print(f"数据矩阵形状: {data_matrix.shape}")

            # 获取参数代码列表 - 从数据矩阵的列名获取，确保与过滤后的数据一致
            # 注意：这里需要从stationary_processed获取列名，而不是从原始parameters
            # 但我们需要在函数调用时传递正确的列名
            param_codes = [p.para_code for p in parameters]

            # 2. 创建tigramite数据对象
            # 确保data_matrix是numpy数组
            if isinstance(data_matrix, pd.DataFrame):
                data_array = data_matrix.values
            else:
                data_array = data_matrix
            
            # 获取正确的样本大小（时间序列长度）
            sample_size = data_array.shape[0]
                
            dataframe = pp.DataFrame(
                data_array,
                var_names=param_codes,
                datatime={0: np.arange(len(data_array))}
            )

            # 3. 选择独立性检验方法
            independence_test = self._get_independence_test()

            # 4. 动态设置PCMCI参数
            if request.max_lag:
                max_lag = request.max_lag
                print(f"使用用户指定的最大滞后期: {max_lag}")
            else:
                # 基于数据特征动态确定最优滞后期
                data_df = pd.DataFrame(data_array, columns=param_codes)
                max_lag = self._determine_optimal_lag(data_df)
                print(f"动态确定的最大滞后期: {max_lag}")

            # 5. 创建PCMCIplus对象 - 改进的PCMCI算法
            pcmci = PCMCI(
                dataframe=dataframe,
                cond_ind_test=independence_test
            )

            # 6. 执行PCMCIplus算法
            print("执行PCMCIplus算法...")
            results = pcmci.run_pcmci(
                tau_max=max_lag, 
                pc_alpha=request.alpha
            )

            # 7. 解析结果
            relationships = self._parse_tigramite_results(
                results, param_codes, parameters, request.alpha, sample_size
            )

            print(f"tigramite PCMCIplus分析完成，发现 {len(relationships)} 个因果关系")
            return relationships, None

        except Exception as e:
            print(f"tigramite PCMCIplus因果分析失败: {e}")
            import traceback
            traceback.print_exc()
            return [], None

    def _get_independence_test(self):
        """获取独立性检验方法 - 直接使用最适合遥测数据的ParCorr"""
        # 对于卫星遥测数据，ParCorr是最佳选择
        # 原因：1) 专门为连续数值数据设计 2) 计算稳定 3) 结果可解释
        # 4) 适合工程参数分析 5) 性能优秀
        return ParCorr()

    def _parse_tigramite_results(self, results: dict, param_codes: List[str],
                                 parameters: List[BParam], alpha: float, sample_size: int) -> List[CausalRelationship]:
        """
        解析tigramite PCMCI结果，使用FDR校正替代Bonferroni
        
        Args:
            results: PCMCI算法结果
            param_codes: 参数代码列表
            parameters: 参数列表
            alpha: 显著性水平
            sample_size: 样本大小（时间序列长度）
            
        Returns:
            关系列表
        """
        relationships = []

        try:
            # 获取结果矩阵
            graph = results['graph']
            p_matrix = results['p_matrix']
            val_matrix = results['val_matrix']

            print(f"结果图形状: {graph.shape}")
            print(f"p值矩阵形状: {p_matrix.shape}")
            print(f"值矩阵形状: {val_matrix.shape}")

            # 创建参数代码到名称的映射
            param_code_to_name = {p.para_code: p.para_name for p in parameters}

            # graph 的形状是 (N, N, tau_max+1)
            num_vars = graph.shape[0]
            max_lag = graph.shape[2] - 1
            print(f"变量数量: {num_vars}, 最大滞后期: {max_lag}")

            # 步骤1: 收集所有有效的p值进行FDR校正
            p_values = []
            valid_links = []  # 存储有效的链接信息 (i, j, lag, p_value, correlation)
            
            for j in range(num_vars):  # 遍历目标变量
                for i in range(num_vars):  # 遍历源变量
                    for lag in range(max_lag + 1):  # 遍历所有时间滞后
                        # 在Tigramite中, graph[i, j, lag] 代表 X_i(t-lag) -> X_j(t)
                        link = graph[i, j, lag]
                        
                        # 检查是否存在边（非空字符串表示存在边）
                        if link != '' and link != 0:
                            p_value = p_matrix[i, j, lag]
                            correlation = val_matrix[i, j, lag]
                            
                            # 排除自相关关系（参数自己对自己的关系）
                            if i != j:
                                p_values.append(p_value)
                                valid_links.append((i, j, lag, p_value, correlation, link))

            print(f"收集到 {len(p_values)} 个有效p值进行FDR校正")

            # 步骤2: 使用FDR校正替代Bonferroni
            if len(p_values) > 0:
                # 对于探索性分析，使用less conservative的方法
                # 先尝试fdr_by（Benjamini-Yekutieli），如果太保守则使用fdr_bh
                try:
                    reject, pvals_corrected, _, _ = multipletests(
                        p_values, alpha=alpha, method='fdr_by'
                    )
                    method_used = "fdr_by"
                except:
                    # 如果fdr_by失败，回退到fdr_bh
                    reject, pvals_corrected, _, _ = multipletests(
                        p_values, alpha=alpha, method='fdr_bh'
                    )
                    method_used = "fdr_bh"
                
                print(f"FDR校正 ({method_used}): {sum(reject)}/{len(reject)} 个关系通过校正")
                print(f"FDR校正前平均p值: {np.mean(p_values):.6f}")
                print(f"FDR校正后平均p值: {np.mean(pvals_corrected):.6f}")
                
                # 比较FDR与Bonferroni的差异
                bonferroni_alpha = alpha / len(p_values)
                bonferroni_reject = [p < bonferroni_alpha for p in p_values]
                print(f"Bonferroni校正: {sum(bonferroni_reject)}/{len(bonferroni_reject)} 个关系通过校正")
                print(f"FDR相比Bonferroni多发现 {sum(reject) - sum(bonferroni_reject)} 个关系")
                
                # 如果发现的关系太少，尝试更宽松的alpha
                if sum(reject) < len(p_values) * 0.01:  # 如果通过率低于1%
                    print("发现的关系过少，尝试使用更宽松的alpha=0.1进行初步筛选...")
                    reject_loose, _, _, _ = multipletests(
                        p_values, alpha=0.1, method='fdr_bh'
                    )
                    additional_found = sum(reject_loose) - sum(reject)
                    if additional_found > 0:
                        print(f"宽松筛选额外发现 {additional_found} 个关系")
                        # 可以选择使用宽松结果或保持原结果
                        # reject = reject_loose  # 取消注释以使用宽松结果
            else:
                reject = []
                pvals_corrected = []

            # 步骤3: 使用FDR校正结果进行关系筛选
            for idx, (i, j, lag, p_value, correlation, link) in enumerate(valid_links):
                # 使用FDR校正后的结果
                if not reject[idx]:
                    continue  # 跳过未通过FDR校正的关系
                
                # 使用增强的统计验证（现在基于FDR校正结果）
                if not self._enhanced_statistical_validation_fdr(p_value, correlation, 
                                                               param_codes[i], param_codes[j], 
                                                               sample_size):
                    continue  # 跳过不满足其他条件的关系
                
                # 计算置信度：基于p值和相关系数的综合评估
                # 使用传递进来的正确样本大小（时间序列长度）
                confidence_temp = self._calculate_confidence(p_value, correlation, sample_size)
                
                source_code = param_codes[i]
                target_code = param_codes[j]

                # 判断关系类型
                if '-->' in str(link):
                    relationship_type = RelationshipType.CAUSAL
                elif '<->' in str(link):
                    relationship_type = RelationshipType.CORRELATION
                else:
                    relationship_type = RelationshipType.CORRELATION

                # 计算因果方向置信度
                direction_confidence = self._assess_causal_direction_confidence(lag, correlation, p_value)
                
                # 综合置信度：结合统计置信度和方向置信度
                confidence = (confidence_temp + direction_confidence) / 2

                # 计算关系强度
                strength = abs(correlation) if correlation is not None else 0.5

                # 生成关系描述
                source_name = param_code_to_name.get(source_code, source_code)
                target_name = param_code_to_name.get(target_code, target_code)

                # 创建带参数名的显示格式
                source_display = f"{source_code}（{source_name}）"
                target_display = f"{target_code}（{target_name}）"
                
                if relationship_type == RelationshipType.CAUSAL:
                    if lag > 0:
                        description = f"{source_display} 在 {lag} 个时间步前对 {target_display} 存在因果关系 (PCMCI算法发现的时间序列因果关系)"
                    else:
                        description = f"{source_display} 对 {target_display} 存在同期因果关系 (PCMCI算法发现的时间序列因果关系)"
                else:
                    if lag > 0:
                        description = f"{source_display} 在 {lag} 个时间步前与 {target_display} 存在相关关系 (PCMCI算法发现的时间序列相关关系)"
                    else:
                        description = f"{source_display} 与 {target_display} 存在同期相关关系 (PCMCI算法发现的时间序列相关关系)"

                # 添加统计信息
                description += f" (p值: {p_value:.6f}, 相关系数: {correlation:.4f}, 置信度: {confidence:.2f}, 方向置信度: {direction_confidence:.2f}, 滞后: {lag})"

                relationship = CausalRelationship(
                    source=source_code,
                    target=target_code,
                    relationship_type=relationship_type,
                    p_value=p_value,
                    correlation=correlation,
                    lag=lag,  # 正确设置滞后值
                    confidence=confidence,
                    strength=strength,
                    description=description
                )
                relationships.append(relationship)

                print(f"发现关系: {source_display} -> {target_display} (lag={lag}), 类型: {relationship_type.value}, p值: {p_value:.6f}, 置信度: {confidence:.2f}")

        except Exception as e:
            print(f"解析tigramite结果失败: {e}")
            import traceback
            traceback.print_exc()

        return relationships


    def _generate_analysis_summary(self, relationships: List[CausalRelationship],
                                   actual_analyzed_parameters: List[BParam], data_quality: DataQualityReport,
                                   diagnostics: dict) -> str:
        """生成分析摘要"""
        summary_parts = []

        # 基本信息 - 使用实际参与分析的参数数量
        summary_parts.append(f"实际参与分析了 {len(actual_analyzed_parameters)} 个参数，共发现 {len(relationships)} 个关联关系。")

        # 数据质量
        quality_level = "优秀" if data_quality.overall_score > 0.8 else "良好" if data_quality.overall_score > 0.6 else "一般"
        summary_parts.append(f"数据质量评分: {data_quality.overall_score:.2f} ({quality_level})")

        # 关系统计
        causal_count = len([r for r in relationships if r.relationship_type == RelationshipType.CAUSAL])
        correlation_count = len([r for r in relationships if r.relationship_type == RelationshipType.CORRELATION])

        if causal_count > 0:
            summary_parts.append(f"发现 {causal_count} 个因果关系")
        if correlation_count > 0:
            summary_parts.append(f"发现 {correlation_count} 个相关关系")

        # 诊断信息
        if diagnostics["statistical_warnings"]:
            summary_parts.append("统计警告:")
            for warning in diagnostics["statistical_warnings"]:
                summary_parts.append(f"  - {warning}")
        
        if diagnostics["suspicious_patterns"]:
            summary_parts.append("可疑模式:")
            for pattern in diagnostics["suspicious_patterns"]:
                summary_parts.append(f"  - {pattern}")

        # 主要发现
        if relationships:
            high_confidence_rels = [r for r in relationships if r.confidence > 0.7]
            if high_confidence_rels:
                summary_parts.append("高置信度关系:")
                for rel in high_confidence_rels[:3]:  # 只显示前3个
                    summary_parts.append(f"  - {rel.description}")

        return "\n".join(summary_parts)

