import asyncio
import logging
from typing import Dict, Any, Optional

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
from services.modal_detection_service import ModalDetectionService, ModalDetectionResult
from services.param_data_service import ParamDataService


class CustomKModalDetectionTestService:
    """
    自定义K值模态识别测试服务
    
    该服务用于测试和演示基于HMM+自定义K值的时序模态识别功能：
    - 支持为每个参数指定不同的K值
    - 分析各状态的统计特征和转移概率
    - 生成详细的可视化分析图表
    - 提供完整的时序模态识别报告
    """

    def __init__(self):
        """初始化自定义K值模态识别测试服务"""
        self.satellite_service = ParamDataService()
        self.modal_detection_service = ModalDetectionService()

        # 测试结果存储
        self.modal_results: Dict[str, ModalDetectionResult] = {}

        # 日志记录器
        self.logger = logging.getLogger("CustomKModalDetectionTestService")

        # 统计信息
        self.test_stats = {
            'total_params_tested': 0,
            'successful_detections': 0,
            'modal_distribution': {},  # {modal_count: frequency}
            'avg_quality_score': 0.0,
            'k_value_usage': {}  # {k_value: frequency}
        }

    async def analyze_satellite_params_modals_with_custom_k(self,
                                                           satellite_id: int,
                                                           query_condition: ParamDataQueryConditionDTO,
                                                           param_k_config: Optional[Dict[str, int]] = None
                                                           ) -> Dict[str, Any]:
        """
        分析卫星参数的时序模态特征（支持自定义K值）
        
        Args:
            satellite_id: 卫星ID
            query_condition: 查询条件
            param_k_config: 参数K值配置字典 {param_id: k_value}，未配置的参数默认K=1

        Returns:
            分析结果字典
        """
        if param_k_config is None:
            param_k_config = {}

        self.logger.info(f"开始分析卫星 {satellite_id} 的参数时序模态特征（自定义K值）")
        self.logger.info(f"K值配置: {param_k_config}")

        # 1. 查询参数数据
        try:
            param_data_dict = await self.satellite_service.query_param_data_for_echarts(query_condition)
            if not param_data_dict:
                return {"error": "未获取到参数数据"}

            self.logger.info(f"成功获取 {len(param_data_dict)} 个参数的数据")

        except Exception as e:
            self.logger.error(f"查询参数数据失败: {e}")
            return {"error": f"查询参数数据失败: {e}"}

        # 2. 获取所有参数数据并限制分析数量
        all_params_data = list(param_data_dict.values())
        self.logger.info(f"获取 {len(all_params_data)} 个参数进行时序模态分析")

        # 3. 执行模态识别
        analysis_results = []

        for param_info in all_params_data:
            param = param_info['param']
            data_list = param_info['data_list']

            # 提取数值数据
            values = [d.param_value for d in data_list if d.param_value is not None]

            if len(values) < 10:  # 时序模态识别需要足够的数据点
                self.logger.warning(f"参数 {param.para_code} 数据量不足，跳过时序模态分析")
                continue

            # 获取该参数的K值配置
            param_id = str(param.id)
            k_value = param_k_config.get(param_id, 2)  # 默认K=1

            # 执行模态识别
            try:
                # 使用指定K值的方法
                modal_result = self.modal_detection_service.detect_modals_with_k(values, k_value)
                detection_method = f"指定K={k_value}"

                # 更新统计信息
                self._update_test_statistics(modal_result, k_value)

                # 构建分析结果
                param_result = {
                    'param_info': {
                        'para_code': param.para_code,
                        'para_name': param.para_name,
                        'param_id': str(param.id)
                    },
                    'k_config': {
                        'configured_k': k_value,
                        'detection_method': detection_method,
                        'final_modal_count': modal_result.optimal_modal_count
                    },
                    'data_analysis': {
                        'total_points': len(values),
                        'value_range': {
                            'min': min(values),
                            'max': max(values),
                            'mean': np.mean(values),
                            'std': np.std(values)
                        }
                    },
                    'modal_detection_result': modal_result,
                    'raw_data': data_list
                }

                analysis_results.append(param_result)

                # 存储结果
                self.modal_results[str(param.id)] = modal_result

                self.logger.info(f"完成参数 {param.para_code} 的时序模态识别，"
                                 f"配置K={k_value}，最终识别出 {modal_result.optimal_modal_count} 个状态，"
                                 f"质量评分: {modal_result.model_quality_score:.3f}")

            except Exception as e:
                self.logger.error(f"分析参数 {param.para_code} 时发生错误: {e}")
                continue

        # 4. 构建总体分析报告
        total_report = {
            'satellite_id': satellite_id,
            'query_condition': query_condition.to_java_dict(),
            'k_config_summary': {
                'param_k_config': param_k_config,
                'total_configured_params': len(param_k_config),
                'default_k_params': len(analysis_results) - len([r for r in analysis_results if r['k_config']['configured_k'] != 1])
            },
            'analysis_summary': {
                'total_params_analyzed': len(analysis_results),
                'test_statistics': self.test_stats.copy(),
                'service_statistics': self.modal_detection_service.get_service_statistics()
            },
            'param_results': analysis_results
        }

        self.logger.info(f"完成自定义K值时序模态识别分析，共分析 {len(analysis_results)} 个参数")

        return total_report

    def generate_comprehensive_report(self, analysis_results: Dict[str, Any]) -> str:
        """
        生成综合分析报告
        
        Args:
            analysis_results: 分析结果
            
        Returns:
            文本报告
        """
        report_lines = []

        # 报告头部
        report_lines.append("=" * 80)
        report_lines.append("卫星参数时序模态识别综合分析报告（自定义K值）")
        report_lines.append("=" * 80)

        # K值配置信息
        k_config_summary = analysis_results['k_config_summary']
        report_lines.append(f"\nK值配置信息:")
        report_lines.append(f"  - 自定义K值参数数量: {k_config_summary['total_configured_params']}")
        report_lines.append(f"  - 默认K=1参数数量: {k_config_summary['default_k_params']}")
        
        if k_config_summary['param_k_config']:
            report_lines.append(f"  - K值配置详情:")
            for param_id, k_value in k_config_summary['param_k_config'].items():
                report_lines.append(f"    参数ID {param_id}: K={k_value}")

        # 总体统计
        summary = analysis_results['analysis_summary']
        report_lines.append(f"\n总体统计信息:")
        report_lines.append(f"  - 分析参数数量: {summary['total_params_analyzed']}")

        # 测试统计
        test_stats = summary['test_statistics']
        if test_stats['total_params_tested'] > 0:
            success_rate = test_stats['successful_detections'] / test_stats['total_params_tested'] * 100
            report_lines.append(f"  - 成功识别率: {success_rate:.1f}%")
            report_lines.append(f"  - 平均质量评分: {test_stats['avg_quality_score']:.3f}")

        # K值使用统计
        k_usage = test_stats['k_value_usage']
        if k_usage:
            report_lines.append(f"\nK值使用统计:")
            for k_value, frequency in sorted(k_usage.items()):
                percentage = frequency / test_stats['total_params_tested'] * 100
                report_lines.append(f"  - K={k_value}: {frequency}个参数 ({percentage:.1f}%)")

        # 状态分布统计
        modal_dist = test_stats['modal_distribution']
        if modal_dist:
            report_lines.append(f"\n最终状态数量分布:")
            for modal_count, frequency in sorted(modal_dist.items()):
                percentage = frequency / test_stats['total_params_tested'] * 100
                report_lines.append(f"  - {modal_count}个状态: {frequency}个参数 ({percentage:.1f}%)")

        # 详细参数分析
        report_lines.append(f"\n详细参数时序模态分析:")
        report_lines.append("-" * 80)

        for param_result in analysis_results['param_results']:
            param_info = param_result['param_info']
            k_config = param_result['k_config']
            data_analysis = param_result['data_analysis']
            modal_result: ModalDetectionResult = param_result['modal_detection_result']

            report_lines.append(f"\n参数: {param_info['para_code']} ({param_info['para_name']})")
            report_lines.append(f"  数据量: {data_analysis['total_points']} 个点")
            report_lines.append(
                f"  数值范围: [{data_analysis['value_range']['min']:.4f}, {data_analysis['value_range']['max']:.4f}]")
            report_lines.append(f"  配置K值: {k_config['configured_k']} ({k_config['detection_method']})")
            report_lines.append(f"  最终状态数量: {k_config['final_modal_count']}")
            report_lines.append(f"  模型质量评分: {modal_result.model_quality_score:.3f}")
            report_lines.append(f"  识别状态: {modal_result.algorithm_status}")

            # 各状态详细信息
            if modal_result.modal_infos:
                report_lines.append(f"  状态详情:")
                for modal_info in modal_result.modal_infos:
                    if modal_info.sample_count > 0:
                        range_str = f"范围=[{modal_info.min_value:.4f}, {modal_info.max_value:.4f}]"
                    else:
                        range_str = "范围=无样本"

                    report_lines.append(f"    状态{modal_info.modal_id}: "
                                        f"均值={modal_info.mean:.4f}, "
                                        f"标准差={modal_info.std:.4f}, "
                                        f"{range_str}, "
                                        f"权重={modal_info.weight:.3f}")

        # 服务统计信息
        service_stats = summary['service_statistics']
        report_lines.append(f"\n服务统计信息:")
        report_lines.append(f"  - 总识别次数: {service_stats['total_detections']}")
        report_lines.append(f"  - 成功率: {service_stats['success_rate']}")

        return "\n".join(report_lines)

    def create_modal_visualization(self, analysis_results: Dict[str, Any]) -> go.Figure:
        """
        创建时序模态识别可视化图表
        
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

        # 创建子图标题
        subplot_titles = []
        for p in valid_params:
            param_info = p['param_info']
            k_config = p['k_config']
            modal_result: ModalDetectionResult = p['modal_detection_result']

            title = (f"{param_info['para_code']} ({param_info['para_name']}) "
                     f"| 配置K={k_config['configured_k']} | 最终状态={k_config['final_modal_count']} "
                     f"| 质量评分={modal_result.model_quality_score:.3f}")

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
            modal_result: ModalDetectionResult = param_result['modal_detection_result']

            # 准备时间和数值数据
            times = [d.satellite_time for d in data_list if d.param_value is not None]
            values = [d.param_value for d in data_list if d.param_value is not None]

            if not times or not values:
                continue

            # 绘制原始时间序列
            fig.add_trace(go.Scatter(
                x=times,
                y=values,
                mode='lines+markers',
                line=dict(color='blue', width=2),
                marker=dict(color='blue', size=4),
                name='参数值',
                hovertemplate='时间: %{x}<br>值: %{y:.4f}<extra></extra>',
                showlegend=(row == 1)
            ), row=row, col=1)

            # 绘制状态区间范围箱体
            if modal_result.modal_infos and times:
                modal_colors = ['rgba(255, 165, 0, 0.2)', 'rgba(0, 255, 0, 0.2)',
                                'rgba(255, 0, 255, 0.2)', 'rgba(0, 191, 255, 0.2)']

                for j, modal_info in enumerate(modal_result.modal_infos):
                    # 使用实际的数据范围，而不是理论置信区间，以匹配报告
                    lower_bound, upper_bound = modal_info.min_value, modal_info.max_value

                    # 绘制区间范围箱体
                    fig.add_shape(
                        type="rect",
                        x0=times[0], y0=lower_bound,
                        x1=times[-1], y1=upper_bound,
                        line=dict(color="Orange", width=2, dash="dash"),
                        fillcolor=modal_colors[j % len(modal_colors)],
                        layer='below',
                        row=row, col=1
                    )

                    # 均值线
                    fig.add_shape(
                        type="line",
                        x0=times[0], y0=modal_info.mean,
                        x1=times[-1], y1=modal_info.mean,
                        line=dict(color="Red", width=2, dash="dot"),
                        row=row, col=1
                    )

            # 设置y轴标签
            fig.update_yaxes(title_text="工程值", row=row, col=1)

        # 设置整体布局
        fig.update_layout(
            title_text="卫星参数时序模态识别分析结果 (HMM + 自定义K值)",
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

    def _update_test_statistics(self, modal_result: ModalDetectionResult, k_value: int):
        """更新测试统计信息"""
        self.test_stats['total_params_tested'] += 1

        # 更新K值使用统计
        if k_value not in self.test_stats['k_value_usage']:
            self.test_stats['k_value_usage'][k_value] = 0
        self.test_stats['k_value_usage'][k_value] += 1

        if modal_result.model_quality_score > 0:
            self.test_stats['successful_detections'] += 1

            # 更新模态分布统计
            modal_count = modal_result.optimal_modal_count
            if modal_count not in self.test_stats['modal_distribution']:
                self.test_stats['modal_distribution'][modal_count] = 0
            self.test_stats['modal_distribution'][modal_count] += 1

            # 更新平均质量评分
            total_successful = self.test_stats['successful_detections']
            current_avg = self.test_stats['avg_quality_score']
            new_avg = (current_avg * (total_successful - 1) + modal_result.model_quality_score) / total_successful
            self.test_stats['avg_quality_score'] = new_avg

    def get_test_summary(self) -> Dict[str, Any]:
        """获取测试汇总信息"""
        return {
            'test_statistics': self.test_stats,
            'service_statistics': self.modal_detection_service.get_service_statistics(),
            'modal_results_count': len(self.modal_results)
        }


async def main():
    """主测试函数"""
    print("=== 卫星参数时序模态识别测试（自定义K值）===\n")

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

    # 2. 初始化自定义K值时序模态识别测试服务
    print("2. 初始化自定义K值时序模态识别测试服务...")
    modal_test_service = CustomKModalDetectionTestService()
    print("✅ 自定义K值时序模态识别测试服务初始化成功")

    # 3. 构建查询条件
    print("3. 构建查询条件...")
    satellite_id = '18'

    # 从数据库获取参数列表（限制10个）
    with Session(engine) as session:
        statement = (
            select(BParam)
            .where(BParam.satellite_id == satellite_id)
            .where(BParam.pkg_id == '1626439459410870304')
            .order_by(BParam.para_code)
            .limit(10)
        )
        results = session.exec(statement)
        all_params = list(results.all())

    print(f"✅ 从数据库获取 {len(all_params)} 个参数")

    # 4. 配置K值（示例：为前几个参数设置不同的K值）
    param_k_config = {}
    if len(all_params) > 0:
        # 为不同参数设置不同的K值作为演示
        for i, param in enumerate(all_params[:5]):  # 前5个参数
            if i == 0:
                param_k_config[str(param.id)] = 2  # 第1个参数：K=2
            elif i == 1:
                param_k_config[str(param.id)] = 3  # 第2个参数：K=3
            elif i == 2:
                param_k_config[str(param.id)] = 1  # 第3个参数：K=1（会使用自动选择）
            # 其他参数不配置，使用默认K=1

    print(f"✅ K值配置: {param_k_config}")
    print(f"✅ 获取所有 {len(all_params)} 个参数进行时序模态识别测试")

    # 构建查询条件
    if not all_params:
        print("❌ 没有找到任何参数，无法进行时序模态识别测试")
        return

    param_ids = [str(p.id) for p in all_params if p.id]
    query_condition = ParamDataQueryConditionDTO(
        satellite_id=satellite_id,
        param_ids=param_ids,
        param_types=[TelemetryTypeEnum.REALTIME],
        time_type=TimeTypeEnum.SATELLITE_TIME,
        search_time_range=[
            "2025-08-17 00:00:00",
            "2025-08-24 00:00:00"
        ],
        accurate_satellite_time=False,
        show_instruction_info=False
    )

    # 5. 执行自定义K值时序模态识别测试
    print("5. 执行自定义K值时序模态识别测试...")
    try:
        analysis_results = await modal_test_service.analyze_satellite_params_modals_with_custom_k(
            satellite_id=satellite_id,
            query_condition=query_condition,
            param_k_config=param_k_config
        )

        if "error" in analysis_results:
            print(f"❌ 分析失败: {analysis_results['error']}")
            return

        print("✅ 自定义K值时序模态识别测试完成")

        # 6. 生成综合分析报告
        print("6. 生成综合分析报告...")
        report = modal_test_service.generate_comprehensive_report(analysis_results)
        print(report)

        # 7. 生成可视化图表
        print("7. 生成可视化图表...")
        fig = modal_test_service.create_modal_visualization(analysis_results)

        # 显示图表
        import plotly.io as pio
        pio.renderers.default = 'browser'
        fig.show()
        print("✅ 可视化图表已生成并显示")

        # 8. 显示测试汇总信息
        print("8. 测试汇总信息:")
        summary = modal_test_service.get_test_summary()
        test_stats = summary['test_statistics']
        service_stats = summary['service_statistics']

        print(f"  - 总测试参数数: {test_stats['total_params_tested']}")
        print(f"  - 成功识别数: {test_stats['successful_detections']}")
        if test_stats['total_params_tested'] > 0:
            success_rate = test_stats['successful_detections'] / test_stats['total_params_tested'] * 100
            print(f"  - 成功率: {success_rate:.1f}%")
        print(f"  - 平均质量评分: {test_stats['avg_quality_score']:.3f}")
        print(f"  - K值使用统计: {test_stats['k_value_usage']}")
        print(f"  - 模态分布统计: {test_stats['modal_distribution']}")

    except Exception as e:
        print(f"❌ 自定义K值时序模态识别测试过程中发生错误: {e}")
        import traceback
        traceback.print_exc()

    print("\n🎉 自定义K值时序模态识别测试完成!")


if __name__ == "__main__":
    asyncio.run(main())

