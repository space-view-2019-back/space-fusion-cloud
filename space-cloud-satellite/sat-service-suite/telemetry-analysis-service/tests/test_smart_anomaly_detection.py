import asyncio
import logging
from typing import Dict, Any

import numpy as np
import plotly.graph_objects as go
from plotly.subplots import make_subplots
from sqlmodel import Session, select

from core.cache import initialize_caches
from core.database import engine
from models.b_param import BParam
from schemas.satellite_telemetry import (
    ParamDataQueryConditionDTO,
    TelemetryTypeEnum,
    TimeTypeEnum
)
from services.satellite_manager_service import SatelliteManagementSystemService
from utils.anomaly_detection_tools import AnomalyDetectionAlgorithmEnum
from utils.param_classifier import ParamClassifier, ParamTypeEnum
from utils.smart_algorithm_selector import SmartAlgorithmSelector, DistributionAnalysis, AnalysisDetails


class SmartAnomalyDetectionService:
    """
    智能异常检测服务
    
    该服务集成了多种异常检测算法，并能够根据数据特征自动选择最适合的算法：
    - 对正态分布数据使用3σ算法
    - 对偏斜数据使用MAD算法
    - 对分布未知或轻度偏斜数据使用IQR算法
    - 提供详细的分布分析和算法选择理由
    """

    def __init__(self):
        """初始化智能异常检测服务"""
        self.satellite_service = SatelliteManagementSystemService()
        self.algorithm_selector = SmartAlgorithmSelector()
        self.param_classifier = ParamClassifier()

        # 异常检测结果存储
        self.anomaly_results: Dict[str, Dict[str, Any]] = {}

        # 日志记录器
        self.logger = logging.getLogger("SmartAnomalyDetectionService")

        # 统计信息
        self.algorithm_usage_stats = {
            AnomalyDetectionAlgorithmEnum.THREE_SIGMA: 0,
            AnomalyDetectionAlgorithmEnum.MAD: 0,
            AnomalyDetectionAlgorithmEnum.IQR: 0,
        }

        # 分布分析统计
        self.distribution_stats = {
            'normal_distribution': 0,
            'non_normal_distribution': 0,
            'insufficient_data': 0
        }

    async def analyze_satellite_params(self,
                                       satellite_id: int,
                                       query_condition: ParamDataQueryConditionDTO) -> Dict[str, Any]:
        """
        分析卫星参数异常情况
        
        Args:
            satellite_id: 卫星ID
            query_condition: 查询条件
            
        Returns:
            分析结果字典
        """
        self.logger.info(f"开始分析卫星 {satellite_id} 的参数异常情况")

        # 1. 查询参数数据
        try:
            param_data_dict = await self.satellite_service.query_param_data_for_echarts(query_condition)
            if not param_data_dict:
                return {"error": "未获取到参数数据"}

            self.logger.info(f"成功获取 {len(param_data_dict)} 个参数的数据")

        except Exception as e:
            self.logger.error(f"查询参数数据失败: {e}")
            return {"error": f"查询参数数据失败: {e}"}

        # 2. 参数分类（筛选数值类参数）
        all_params = [item['param'] for item in param_data_dict.values()]
        classification_results = self.param_classifier.classify_params(all_params)

        # 筛选出数值类参数
        numeric_params_data = []
        for param_id, param_info in param_data_dict.items():
            param = param_info['param']
            if param.id and param.id in classification_results:
                param_type = classification_results[param.id]
                if param_type == ParamTypeEnum.NUMERIC:
                    numeric_params_data.append(param_info)

        self.logger.info(f"筛选出 {len(numeric_params_data)} 个数值类参数")

        # 3. 执行智能异常检测
        analysis_results = []

        for param_info in numeric_params_data:
            param = param_info['param']
            data_list = param_info['data_list']

            # 提取数值数据
            values = [d.param_value for d in data_list if d.param_value is not None]

            if len(values) < 3:
                self.logger.warning(f"参数 {param.para_code} 数据量不足，跳过分析")
                continue
            
            # 转换为NumPy数组
            values_array = np.array(values)

            # 执行智能异常检测
            try:
                anomaly_results, distribution_analysis = self.algorithm_selector.select_and_detect(values_array)

                # 更新统计信息
                self._update_statistics(distribution_analysis)

                # 计算异常统计
                anomaly_count = sum(1 for r in anomaly_results if r.is_anomaly)
                anomaly_rate = anomaly_count / len(anomaly_results) if anomaly_results else 0

                # 获取正常值区间（使用切换后的算法）
                normal_range = self.algorithm_selector.get_normal_range(values_array, distribution_analysis.recommended_algorithm)

                # 构建分析结果
                param_result = {
                    'param_info': {
                        'para_code': param.para_code,
                        'para_name': param.para_name,
                        'param_id': str(param.id)
                    },
                    'data_analysis': {
                        'total_points': len(values),
                        'anomaly_count': anomaly_count,
                        'anomaly_rate': anomaly_rate,
                        'value_range': {
                            'min': min(values),
                            'max': max(values),
                            'mean': np.mean(values),
                            'std': np.std(values)
                        }
                    },
                    'distribution_analysis': {
                        'is_normal': distribution_analysis.is_normal,
                        'normality_test_p_value': distribution_analysis.normality_test_p_value,
                        'skewness': distribution_analysis.skewness,
                        'kurtosis': distribution_analysis.kurtosis,
                        'selected_algorithm': distribution_analysis.recommended_algorithm
                    },
                    'analysis_details': distribution_analysis.analysis_details,
                    'anomaly_results': anomaly_results,
                    'normal_range': normal_range,
                    'raw_data': data_list
                }

                analysis_results.append(param_result)

                # 存储结果
                self.anomaly_results[str(param.id)] = param_result

                self.logger.info(f"完成参数 {param.para_code} 的异常检测，"
                                 f"使用算法: {distribution_analysis.recommended_algorithm}, "
                                 f"异常率: {anomaly_rate:.2%}")

            except Exception as e:
                self.logger.error(f"分析参数 {param.para_code} 时发生错误: {e}")
                continue

        # 4. 构建总体分析报告
        total_report = {
            'satellite_id': satellite_id,
            'query_condition': query_condition.to_java_dict(),
            'analysis_summary': {
                'total_params_analyzed': len(analysis_results),
                'algorithm_usage': self.algorithm_usage_stats.copy(),
                'distribution_stats': self.distribution_stats.copy()
            },
            'param_results': analysis_results
        }

        self.logger.info(f"完成智能异常检测分析，共分析 {len(analysis_results)} 个参数")

        return total_report

    def generate_analysis_report(self, analysis_results: Dict[str, Any]) -> str:
        """
        生成文本分析报告
        
        Args:
            analysis_results: 分析结果
            
        Returns:
            文本报告
        """
        report_lines = []

        # 报告头部
        report_lines.append("=" * 80)
        report_lines.append("智能异常检测分析报告")
        report_lines.append("=" * 80)

        # 总体统计
        summary = analysis_results['analysis_summary']
        report_lines.append(f"\n总体统计信息:")
        report_lines.append(f"  - 分析参数数量: {summary['total_params_analyzed']}")

        # 算法使用统计
        report_lines.append(f"\n算法使用统计:")
        for algorithm, count in summary['algorithm_usage'].items():
            percentage = (count / summary['total_params_analyzed'] * 100) if summary['total_params_analyzed'] > 0 else 0
            report_lines.append(f"  - {algorithm.value}: {count}个参数 ({percentage:.1f}%)")

        # 分布类型统计
        report_lines.append(f"\n数据分布统计:")
        for dist_type, count in summary['distribution_stats'].items():
            percentage = (count / summary['total_params_analyzed'] * 100) if summary['total_params_analyzed'] > 0 else 0
            report_lines.append(f"  - {dist_type}: {count}个参数 ({percentage:.1f}%)")

        # 详细参数分析
        report_lines.append(f"\n详细参数分析:")
        report_lines.append("-" * 80)

        for param_result in analysis_results['param_results']:
            param_info = param_result['param_info']
            data_analysis = param_result['data_analysis']
            dist_analysis = param_result['distribution_analysis']
            details: AnalysisDetails = param_result['analysis_details']

            report_lines.append(f"\n参数: {param_info['para_code']} ({param_info['para_name']})")
            report_lines.append(f"  数据量: {data_analysis['total_points']} 个点")
            report_lines.append(f"  异常数量: {data_analysis['anomaly_count']} 个")
            report_lines.append(f"  异常率: {data_analysis['anomaly_rate']:.2%}")
            report_lines.append(
                f"  数值范围: [{data_analysis['value_range']['min']:.4f}, {data_analysis['value_range']['max']:.4f}]")
            if details.skewness_evaluation and details.kurtosis_evaluation:
                report_lines.append(
                    f"  分布特征: {details.skewness_evaluation}, {details.kurtosis_evaluation}")
            report_lines.append(
                f"  正态性检验: {'通过' if dist_analysis['is_normal'] else '不通过'} (p={dist_analysis['normality_test_p_value']:.4f})")
            report_lines.append(f"  选择算法: {dist_analysis['selected_algorithm']}")
            report_lines.append(f"  选择理由: {details.algorithm_selection_reason}")

            if param_result['normal_range']:
                normal_range = param_result['normal_range']
                report_lines.append(f"  正常区间: [{normal_range.lower_bound:.4f}, {normal_range.upper_bound:.4f}]")

        return "\n".join(report_lines)

    def create_visualization(self, analysis_results: Dict[str, Any]) -> go.Figure:
        """
        创建可视化图表
        
        Args:
            analysis_results: 分析结果
            
        Returns:
            Plotly图表对象
        """
        param_results = analysis_results['param_results']

        if not param_results:
            # 创建空图表
            fig = go.Figure()
            fig.add_annotation(
                text="没有可视化的参数数据",
                xref="paper", yref="paper",
                x=0.5, y=0.5, showarrow=False,
                font=dict(size=20)
            )
            return fig

        # 过滤出有效数据的参数
        valid_params = [p for p in param_results if p['data_analysis']['total_points'] > 0]

        if not valid_params:
            fig = go.Figure()
            fig.add_annotation(
                text="没有有效的参数数据",
                xref="paper", yref="paper",
                x=0.5, y=0.5, showarrow=False,
                font=dict(size=20)
            )
            return fig

        # 计算图表高度
        rows_count = len(valid_params)
        subplot_height_px = 600
        spacing_px = 30
        total_height = rows_count * subplot_height_px + (rows_count - 1) * spacing_px
        vertical_spacing = spacing_px / total_height if rows_count > 1 else 0

        # 创建改进的子图标题，包含算法信息和统计信息
        subplot_titles = []
        for p in valid_params:
            param_info = p['param_info']
            dist_analysis = p['distribution_analysis']
            data_analysis = p['data_analysis']
            normal_range = p['normal_range']
            
            # 构建更详细的标题
            algorithm_name = self._get_algorithm_display_name(dist_analysis['selected_algorithm'])
            
            # 添加关键统计信息
            stats_info = f"异常率:{data_analysis['anomaly_rate']:.1%}"
            
            # 添加正常值区间信息
            if normal_range:
                interval_info = f"正常区间:[{normal_range.lower_bound:.4f}, {normal_range.upper_bound:.4f}]"
            else:
                interval_info = "正常区间:无"
            
            # 组合完整标题
            title = (f"{param_info['para_code']} ({param_info['para_name']}) "
                    f"| 算法:{algorithm_name} | {stats_info} | {interval_info}")
            
            subplot_titles.append(title)

        fig = make_subplots(
            rows=rows_count,
            cols=1,
            subplot_titles=subplot_titles,
            shared_xaxes=True,
            vertical_spacing=vertical_spacing
        )

        # 为每个参数创建可视化
        for i, param_result in enumerate(valid_params):
            row = i + 1

            # 获取数据
            data_list = param_result['raw_data']
            anomaly_results = param_result['anomaly_results']
            normal_range = param_result['normal_range']
            dist_analysis = param_result['distribution_analysis']

            # 准备时间和数值数据
            times = [d.satellite_time for d in data_list if d.param_value is not None]
            values = [d.param_value for d in data_list if d.param_value is not None]

            if not times or not values:
                continue

            # 绘制完整的时间序列连线（包括所有点）
            fig.add_trace(go.Scatter(
                x=times,
                y=values,
                mode='lines+markers',
                line=dict(color='green', width=2),
                marker=dict(color='green', size=4),
                name='参数值',
                hovertemplate='时间: %{x}<br>值: %{y:.4f}<extra></extra>',
                showlegend=(row == 1)
            ), row=row, col=1)

            # 提取异常值用于叠加显示
            anomaly_times = []
            anomaly_values = []
            for j, (time, value) in enumerate(zip(times, values)):
                if j < len(anomaly_results) and anomaly_results[j].is_anomaly:
                    anomaly_times.append(time)
                    anomaly_values.append(value)

            # 在异常值位置叠加红色标记
            if anomaly_times:
                fig.add_trace(go.Scatter(
                    x=anomaly_times,
                    y=anomaly_values,
                    mode='markers',
                    marker=dict(color='red', size=8, symbol='circle'),
                    name='异常值',
                    hovertemplate='时间: %{x}<br>值: %{y:.4f}<extra></extra>',
                    showlegend=(row == 1)
                ), row=row, col=1)

            # 绘制正常区间边界
            if normal_range and times:
                # 下界线
                fig.add_shape(
                    type="line",
                    x0=times[0],
                    y0=normal_range.lower_bound,
                    x1=times[-1],
                    y1=normal_range.lower_bound,
                    line=dict(color='orange', width=2, dash="dot"),
                    row=row, col=1
                )
                # 上界线
                fig.add_shape(
                    type="line",
                    x0=times[0],
                    y0=normal_range.upper_bound,
                    x1=times[-1],
                    y1=normal_range.upper_bound,
                    line=dict(color='orange', width=2, dash="dot"),
                    row=row, col=1
                )

            # 设置y轴标签
            fig.update_yaxes(title_text="工程值", row=row, col=1)

        # 设置整体布局
        fig.update_layout(
            title_text="智能异常检测分析结果 - 多算法自适应检测",
            height=total_height,
            showlegend=True,
            legend=dict(
                orientation="h",
                yanchor="bottom",
                y=1.02,
                xanchor="right",
                x=1
            ),
            hovermode='x unified'
        )

        # 设置x轴标签
        fig.update_xaxes(title_text="星上时间", row=rows_count, col=1)

        return fig

    def _get_algorithm_display_name(self, algorithm: AnomalyDetectionAlgorithmEnum) -> str:
        """获取算法的显示名称"""
        display_names = {
            AnomalyDetectionAlgorithmEnum.THREE_SIGMA: '3σ',
            AnomalyDetectionAlgorithmEnum.MAD: 'MAD',
            AnomalyDetectionAlgorithmEnum.IQR: 'IQR'
        }
        return display_names.get(algorithm, algorithm.value.upper())



    def _update_statistics(self, distribution_analysis: DistributionAnalysis):
        """更新统计信息"""
        # 更新算法使用统计
        algorithm = distribution_analysis.recommended_algorithm
        if algorithm in self.algorithm_usage_stats:
            self.algorithm_usage_stats[algorithm] += 1

        # 更新分布类型统计
        if distribution_analysis.analysis_details.data_points < self.algorithm_selector.min_data_points:
            self.distribution_stats['insufficient_data'] += 1
        elif distribution_analysis.is_normal:
            self.distribution_stats['normal_distribution'] += 1
        else:
            self.distribution_stats['non_normal_distribution'] += 1

    def get_service_statistics(self) -> Dict[str, Any]:
        """获取服务统计信息"""
        return {
            'algorithm_usage_stats': self.algorithm_usage_stats,
            'distribution_stats': self.distribution_stats,
            'total_params_analyzed': sum(self.algorithm_usage_stats.values()),
            'algorithm_selector_config': self.algorithm_selector.get_algorithm_statistics()
        }


async def main():
    """主测试函数"""
    print("=== 智能异常检测测试 ===\n")

    # 配置日志
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')

    # 1. 初始化应用组件
    print("1. 初始化应用缓存...")
    try:
        initialize_caches()
        print("✅ 缓存初始化成功")
    except Exception as e:
        print(f"❌ 缓存初始化失败: {e}")
        return

    # 2. 初始化智能异常检测服务
    print("2. 初始化智能异常检测服务...")
    smart_service = SmartAnomalyDetectionService()
    print("✅ 智能异常检测服务初始化成功")

    # 3. 构建查询条件
    print("3. 构建查询条件...")
    satellite_id = 20

    # 从数据库获取参数列表
    with Session(engine) as session:
        statement = (
            select(BParam)
            .where(BParam.satellite_id == satellite_id)
            .order_by(BParam.para_code)
        )
        results = session.exec(statement)
        all_params = list(results.all())

    print(f"✅ 从数据库获取 {len(all_params)} 个参数")

    # 筛选数值类参数
    classification_results = ParamClassifier.classify_params(all_params)
    numeric_params = []
    for param in all_params:
        if param.id and param.id in classification_results:
            param_type = classification_results[param.id]
            if param_type == ParamTypeEnum.NUMERIC:
                numeric_params.append(param)
    numeric_params = numeric_params[:100]

    print(f"✅ 筛选出 {len(numeric_params)} 个数值类参数")

    # 构建查询条件
    numeric_param_ids = [str(p.id) for p in numeric_params if p.id]
    query_condition = ParamDataQueryConditionDTO(
        satellite_id=satellite_id,
        param_ids=numeric_param_ids,
        param_types=[TelemetryTypeEnum.REALTIME],
        time_type=TimeTypeEnum.SATELLITE_TIME,
        search_time_range=[
            "2025-07-01 00:00:00",
            "2025-07-04 00:00:00"
        ],
        accurate_satellite_time=False,
        show_instruction_info=False
    )

    # 4. 执行智能异常检测
    print("4. 执行智能异常检测...")
    try:
        analysis_results = await smart_service.analyze_satellite_params(
            satellite_id=satellite_id,
            query_condition=query_condition
        )

        if "error" in analysis_results:
            print(f"❌ 分析失败: {analysis_results['error']}")
            return

        print("✅ 智能异常检测完成")

        # 5. 生成分析报告
        print("5. 生成分析报告...")
        report = smart_service.generate_analysis_report(analysis_results)
        print(report)

        # 6. 生成可视化图表
        print("6. 生成可视化图表...")
        fig = smart_service.create_visualization(analysis_results)

        # 显示图表
        import plotly.io as pio
        pio.renderers.default = 'browser'
        fig.show()
        print("✅ 可视化图表已生成并显示")

        # 7. 显示服务统计信息
        print("7. 服务统计信息:")
        stats = smart_service.get_service_statistics()
        usage_stats_str = {k.value: v for k, v in stats['algorithm_usage_stats'].items()}
        print(f"  - 总分析参数数: {stats['total_params_analyzed']}")
        print(f"  - 算法使用统计: {usage_stats_str}")
        print(f"  - 分布类型统计: {stats['distribution_stats']}")

    except Exception as e:
        print(f"❌ 智能异常检测过程中发生错误: {e}")
        import traceback
        traceback.print_exc()

    print("\n🎉 智能异常检测测试完成!")


if __name__ == "__main__":
    asyncio.run(main())
