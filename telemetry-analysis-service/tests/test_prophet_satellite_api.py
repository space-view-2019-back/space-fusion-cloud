import asyncio
import logging

import plotly.graph_objects as go
from plotly.subplots import make_subplots
# 从 SQLModel 和数据库引擎中导入必要的模块
from sqlmodel import Session, select

from core.cache import initialize_caches
from core.database import engine
from models.b_param import BParam
from utils.param_classifier import ParamTypeEnum
from schemas.satellite_telemetry import (
    ParamDataQueryConditionDTO,
    TelemetryTypeEnum,
    TimeTypeEnum
)
from services.prophet_anomaly_detector import ParamProphetProcessor
from services.satellite_manager_service import SatelliteManagementSystemService
from utils.param_classifier import ParamClassifier


async def main():
    """测试卫星运管系统API调用与Prophet异常检测可视化"""
    print("=== 卫星运管系统 Prophet 异常检测测试 ===\n")

    # 配置日志以便观察Prophet训练过程
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')

    # 0. 初始化应用组件 (缓存等)
    print("0. 初始化应用缓存...")
    try:
        initialize_caches()
        print("✅ 缓存初始化成功。")
    except Exception as e:
        print(f"❌ 缓存初始化失败: {e}")
        print("请检查数据库连接配置 (.env) 和网络是否正常。")
        return

    # 1. 初始化服务
    service = SatelliteManagementSystemService()
    print("\n1. 服务初始化完成。")

    # 2. 检查.env文件中的SYSTEM_KEY是否配置
    if not service.system_key:
        print("❌ 错误: SYSTEM_KEY 未在 .env 文件中配置。")
        return
    print("✅ SYSTEM_KEY 已从 .env 文件加载。")

    # 3. 构建查询条件
    print("\n2. 构建查询条件...")
    satellite_id = 20
    target_pkg_id = 1632985252131504130

    # 从本地数据库获取参数ID列表，用于引导API查询
    print(f"正在从数据库查询 satellite_id={satellite_id}, pkg_id={target_pkg_id} 的参数...")
    with Session(engine) as session:
        statement = (
            select(BParam)
            .where(BParam.satellite_id == satellite_id)
            # .where(BParam.pkg_id == target_pkg_id)
            .order_by(BParam.para_code)
            # .limit(50)  # 增加参数数量以获得更多数值类参数
        )
        results = session.exec(statement)
        all_params = list(results.all())
    print(f"✅ 数据库查询完成，获取到 {len(all_params)} 个参数。")

    if not all_params:
        print("❌ 未找到任何参数，请检查查询条件或数据库。")
        return

    # 4. 执行参数分类，筛选出数值类参数
    print("\n3. 执行参数分类，筛选数值类参数...")
    classification_results = ParamClassifier.classify_params(all_params)

    # 筛选出数值类参数
    numeric_params = []
    for param in all_params:
        if param.id and param.id in classification_results:
            param_type, _ = classification_results[param.id]
            if param_type == ParamTypeEnum.NUMERIC:
                numeric_params.append(param)

    # 只截取前200个数值类参数
    numeric_params = numeric_params[:50]

    print(f"✅ 参数分类完成！")
    print(f"  - 总参数数量: {len(all_params)}")
    print(f"  - 数值类参数数量: {len(numeric_params)}")

    # 显示分类统计
    type_counts = {}
    for param in all_params:
        if param.id and param.id in classification_results:
            param_type, _ = classification_results[param.id]
            type_counts[param_type] = type_counts.get(param_type, 0) + 1

    for param_type, count in type_counts.items():
        percentage = (count / len(all_params) * 100) if all_params else 0
        print(f"  - {param_type.value}: {count}个 ({percentage:.1f}%)")

    if not numeric_params:
        print("❌ 未找到数值类参数，无法进行Prophet异常检测。")
        return

    print(f"\n将对以下 {len(numeric_params)} 个数值类参数进行Prophet异常检测:")
    for param in numeric_params[:10]:  # 显示前10个
        print(f"  - {param.para_code}: {param.para_name}")
    if len(numeric_params) > 10:
        print(f"  ... 还有 {len(numeric_params) - 10} 个参数")

    # 5. 构建API查询条件（仅查询数值类参数）
    numeric_param_ids = [str(p.id) for p in numeric_params if p.id]
    print(f"\n4. 构建API查询条件（仅数值类参数）...")
    print(f"筛选后数值类参数数量: {len(numeric_param_ids)}")

    query_condition = ParamDataQueryConditionDTO(
        satellite_id=satellite_id,
        param_ids=numeric_param_ids,
        param_types=[TelemetryTypeEnum.REALTIME],
        time_type=TimeTypeEnum.SATELLITE_TIME,
        search_time_range=[
            "2025-01-01 00:00:00",
            "2025-01-04 00:00:00"
        ],
        accurate_satellite_time=False,
        show_instruction_info=False
    )
    print(f"查询条件: {query_condition.to_java_dict()}")

    # 6. 调用API查询遥测数据（仅数值类参数）
    print("\n5. 调用遥测数据查询接口（仅数值类参数）...")
    try:
        param_data_dict = await service.query_param_data_for_echarts(query_condition)
        if not param_data_dict:
            print("❌ 查询失败或未返回任何数据。")
            return

        # 核心修复：以API返回的数据为准，并按para_code在内存中重新排序
        print("✅ API数据接收成功，正在按 para_code 进行内存排序...")
        sorted_api_results = sorted(
            list(param_data_dict.values()),
            key=lambda item: (item['param'].para_code is None, item['param'].para_code)
        )
        print("✅ 内存排序完成。")

        # 直接为每个参数创建Prophet处理器
        prophet_analysis_results = {}

        print(f"✅ 查询成功! 共获取 {len(sorted_api_results)} 个数值类参数。")

        # 7. 执行 Prophet 异常检测（仅对数值类参数）
        print("\n6. 执行 Prophet 时序异常检测（仅数值类参数）...")
        # 严格按照内存中排序后的列表进行迭代
        for param_info in sorted_api_results:
            b_param = param_info['param']
            data_list = param_info['data_list']
            param_id = str(b_param.id)  # 使用从API获取的真实ID

            print(f"处理数值类参数 {b_param.para_code}_{b_param.para_name} 总计 {len(data_list)} 条数据")

            # 创建Prophet处理器
            processor = ParamProphetProcessor(
                b_param,
                confidence_level=0.99  # 99%置信度，降低敏感度
            )

            try:
                # 批量添加数据点进行训练和预测
                processor.batch_add_data_points(data_list)

                # 检查是否成功产生了预测结果
                stats = processor.get_anomaly_statistics()
                if "error" not in stats:
                    prophet_analysis_results[param_id] = processor
                    print(f"✅ 数值类参数 {b_param.para_code} 处理成功，异常率: {stats['anomaly_rate']:.2%}")
                else:
                    print(f"⚠️ 数值类参数 {b_param.para_code} 处理失败: {stats['error']}")

            except Exception as e:
                print(f"❌ 处理数值类参数 {b_param.para_code} 时发生错误: {e}")
                continue

        if not prophet_analysis_results:
            print("❌ Prophet 分析失败或未产生结果。")
            return
        print("✅ Prophet 分析完成。")

        # 8. 打印分析统计信息
        print("\n7. Prophet 分析统计信息（仅数值类参数）:")
        # 严格按照内存中排序后的列表进行迭代
        for param_info in sorted_api_results:
            b_param = param_info['param']
            param_id = str(b_param.id)

            if param_id not in prophet_analysis_results:
                continue  # 跳过处理失败或没有数据的参数

            processor = prophet_analysis_results[param_id]
            stats = processor.get_anomaly_statistics()

            if "error" not in stats:
                param_display = f"{b_param.para_code} ({b_param.para_name})"
                print(f"数值类参数 {param_display}:")
                print(f"  - 总数据点: {stats['total_data_points']}")
                print(f"  - 预测数据点: {stats['predicted_points']}")
                print(f"  - 异常点数: {stats['anomaly_points']}")
                print(f"  - 异常率: {stats['anomaly_rate']:.2%}")
                print(f"  - 置信度: {stats['confidence_level']:.0%}")
                print(f"  - 平均异常分数: {stats['avg_anomaly_score']:.4f}")
                print(f"  - 最大异常分数: {stats['max_anomaly_score']:.4f}")
                if stats['super_interval']['lower_bound'] is not None:
                    print(
                        f"  - 超级区间: [{stats['super_interval']['lower_bound']:.4f}, {stats['super_interval']['upper_bound']:.4f}]")

                # 添加异常值详细分析
                data_list = param_info['data_list']
                anomaly_points = [d for d in data_list if hasattr(d,
                                                                  'prophet_prediction') and d.prophet_prediction and d.prophet_prediction.is_anomaly]
                normal_points = [d for d in data_list if hasattr(d,
                                                                 'prophet_prediction') and d.prophet_prediction and not d.prophet_prediction.is_anomaly]

                if anomaly_points:
                    anomaly_values = [d.param_value for d in anomaly_points]
                    print(f"  - 异常值范围: [{min(anomaly_values):.6f}, {max(anomaly_values):.6f}]")
                    if normal_points:
                        normal_values = [d.param_value for d in normal_points]
                        print(f"  - 正常值范围: [{min(normal_values):.6f}, {max(normal_values):.6f}]")

                    # 显示前几个异常值的详细信息
                    print(f"  - 前5个异常值:")
                    for i, point in enumerate(anomaly_points[:5]):
                        prediction = point.prophet_prediction if hasattr(point, 'prophet_prediction') else None
                        if prediction:
                            print(f"    时间: {point.satellite_time}, 实际值: {point.param_value:.6f}, "
                                  f"异常分数: {prediction.anomaly_score:.4f}, 预测值: {prediction.yhat:.6f}")

        # 9. 生成增强的可视化图表（仅数值类参数）
        print("\n8. 生成 Prophet 可视化图表（仅数值类参数）...")

        # 再次使用排序后的列表，筛选出那些成功处理并有结果的参数
        all_plottable_items = [
            item for item in sorted_api_results
            if str(item['param'].id) in prophet_analysis_results
        ]

        # 过滤掉超级区间为空或置信区间过窄的参数
        plottable_items = []
        filtered_out_count = 0
        print("\n筛选超级区间为空或置信区间过窄的参数...")
        for item in all_plottable_items:
            param_id = str(item['param'].id)
            processor = prophet_analysis_results[param_id]
            super_interval = processor.get_super_interval()

            reason = ""
            if super_interval is None:
                reason = "超级区间为空"
            elif (super_interval.super_upper_bound is not None and
                  super_interval.super_lower_bound is not None and
                  (super_interval.super_upper_bound - super_interval.super_lower_bound) < 0.001):
                reason = f"置信区间过窄({super_interval.super_upper_bound - super_interval.super_lower_bound:.6f})"

            if reason:
                filtered_out_count += 1
                param_display = f"{item['param'].para_code} ({item['param'].para_name})"
                print(f"  - 过滤参数 {param_display}，原因: {reason}")
            else:
                plottable_items.append(item)

        print(f"筛选完成: 已过滤 {filtered_out_count} 个参数，剩余 {len(plottable_items)} 个参数将用于绘图。")

        if not plottable_items:
            print("⚠️ 未找到符合绘图条件的参数。")
            return

        # 为图表标题准备参数代号和名称的映射
        param_titles = {
            str(item['param'].id): f"{item['param'].para_code or ''} {item['param'].para_name or ''}".strip()
            for item in plottable_items
        }

        # 计算图表高度
        subplot_height_px = 600
        spacing_px = 30
        rows_count = len(plottable_items)
        if rows_count > 0:
            total_height = rows_count * subplot_height_px + (rows_count - 1) * spacing_px
            if rows_count > 1:
                vertical_spacing = spacing_px / total_height
            else:
                vertical_spacing = 0
        else:
            total_height = 900
            vertical_spacing = 0

        fig = make_subplots(
            rows=rows_count,
            cols=1,
            subplot_titles=[param_titles[str(item['param'].id)] for item in plottable_items],
            shared_xaxes=True,
            vertical_spacing=vertical_spacing
        )

        # 为每个数值类参数创建Prophet可视化，严格按照排序后的列表
        for i, item_info in enumerate(plottable_items):
            b_param = item_info['param']
            param_id = str(b_param.id)
            processor = prophet_analysis_results[param_id]
            row = i + 1

            # 获取当前参数的所有数据点
            data_list = item_info['data_list']
            current_param_data = [
                d for d in data_list
                if d.param_value is not None and hasattr(d, 'prophet_prediction') and d.prophet_prediction is not None
            ]

            if not current_param_data:
                continue

            # 提取时间序列数据（接口返回的数据已经按时间有序排列）
            times = [d.satellite_time for d in current_param_data]
            actual_values = [d.param_value for d in current_param_data]
            predicted_values = [d.prophet_prediction.yhat for d in current_param_data]
            lower_bounds = [d.prophet_prediction.yhat_lower for d in current_param_data]
            upper_bounds = [d.prophet_prediction.yhat_upper for d in current_param_data]

            # 只提取异常点数据
            anomaly_times = [times[j] for j, d in enumerate(current_param_data) if
                             d.prophet_prediction and d.prophet_prediction.is_anomaly]
            anomaly_values = [actual_values[j] for j, d in enumerate(current_param_data) if
                              d.prophet_prediction and d.prophet_prediction.is_anomaly]

            # 1. 绘制实际值折线（所有点）
            fig.add_trace(go.Scatter(
                x=times,
                y=actual_values,
                mode='lines',
                line=dict(color='green', width=2),
                name='实际值',
                hovertemplate='时间: %{x}<br>值: %{y:.4f}<extra></extra>',
                showlegend=(row == 1)
            ), row=row, col=1)

            # 2. 绘制Prophet预测值折线
            fig.add_trace(go.Scatter(
                x=times,
                y=predicted_values,
                mode='lines',
                line=dict(color='blue', width=1, dash='dash'),
                name='预测值',
                hovertemplate='时间: %{x}<br>预测值: %{y:.4f}<extra></extra>',
                showlegend=(row == 1)
            ), row=row, col=1)

            # 3. 绘制置信区间（填充区域）
            fig.add_trace(go.Scatter(
                x=times + times[::-1],  # x坐标：正向+反向
                y=upper_bounds + lower_bounds[::-1],  # y坐标：上界+下界（反向）
                fill='toself',
                fillcolor='rgba(0,100,80,0.2)',
                line=dict(color='rgba(255,255,255,0)'),
                name='置信区间',
                hoverinfo='skip',
                showlegend=(row == 1)
            ), row=row, col=1)

            # 4. 仅对异常点叠加红色圆形 marker
            if anomaly_times:
                fig.add_trace(go.Scatter(
                    x=anomaly_times,
                    y=anomaly_values,
                    mode='markers',
                    marker=dict(color='red', size=12, symbol='circle'),
                    name='异常数据',
                    hovertemplate='时间: %{x}<br>值: %{y:.4f}<extra></extra>',
                    showlegend=(row == 1)
                ), row=row, col=1)

            # 5. 添加超级区间边界线
            super_interval = processor.get_super_interval()
            if super_interval and times:
                # 下界线
                fig.add_shape(
                    type="line",
                    x0=times[0],
                    y0=super_interval.super_lower_bound,
                    x1=times[-1],
                    y1=super_interval.super_lower_bound,
                    line=dict(color="orange", width=2, dash="dot"),
                    row=row, col=1
                )
                # 上界线
                fig.add_shape(
                    type="line",
                    x0=times[0],
                    y0=super_interval.super_upper_bound,
                    x1=times[-1],
                    y1=super_interval.super_upper_bound,
                    line=dict(color="orange", width=2, dash="dot"),
                    row=row, col=1
                )

            # 设置y轴标签
            fig.update_yaxes(title_text="工程值", row=row, col=1)

        # 设置整体图表布局
        fig.update_layout(
            title_text="卫星遥测参数Prophet异常检测分析（仅数值类参数）",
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

        # 设置x轴标签（只在最后一个子图）
        fig.update_xaxes(title_text="星上时间", row=rows_count, col=1)

        # 显示图表
        import plotly.io as pio
        pio.renderers.default = 'browser'
        fig.show()
        print("✅ Prophet 可视化图表已生成并显示（仅数值类参数）。")

    except Exception as e:
        print(f"❌ 调用或分析过程中发生异常: {e}")
        import traceback
        traceback.print_exc()

    print("\n🎉 数值类参数 Prophet 测试完成!")


if __name__ == "__main__":
    asyncio.run(main())
