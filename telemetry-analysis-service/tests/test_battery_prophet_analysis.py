import asyncio
import logging
import os
import sys

# 将项目根目录添加到Python路径中，以解决模块导入问题
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..')))

import pandas as pd
import plotly.graph_objects as go
from plotly.subplots import make_subplots
from prophet import Prophet
from sqlmodel import Session, select, and_

from core.cache import initialize_caches
from core.database import engine
from models.b_param import BParam
from schemas.satellite_telemetry import ParamDataQueryConditionDTO, TelemetryTypeEnum, TimeTypeEnum
from services.satellite_manager_service import SatelliteManagementSystemService
from scipy.signal import find_peaks
from services.tle_service import TleService
from scipy.stats import linregress


class BatteryDegradationAnalysis:
    """
    蓄电池性能衰减分析服务

    该服务利用 Prophet 时间序列分析模型，专门用于检测卫星蓄电池电压等关键参数的长期衰减趋势。
    通过将时间序列分解为长期趋势、季节性（周期性）和节假日效应，可以清晰地识别出：
    - 由轨道周期（充放电）引起的固定周期性波动。
    - 由电池老化引起的电压缓慢下降的长期趋势。
    """

    def __init__(self):
        """初始化服务"""
        self.satellite_service = SatelliteManagementSystemService()
        self.tle_service = TleService()  # 实例化TleService
        self.logger = logging.getLogger("BatteryDegradationAnalysis")
        logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')

    async def find_battery_voltage_params(self, satellite_id: int) -> list[BParam]:
        """
        查找指定卫星的蓄电池电压相关参数（排除单体电池）

        Args:
            satellite_id: 卫星ID

        Returns:
            BParam模型对象列表
        """
        self.logger.info(f"正在为卫星 {satellite_id} 查询总蓄电池电压参数 (排除单体)...")
        with Session(engine) as session:
            statement = (
                select(BParam)
                .where(
                    and_(
                        BParam.satellite_id == satellite_id,
                        BParam.para_name.contains("蓄电池"),
                        BParam.para_name.contains("电压"),
                        ~BParam.para_name.contains("单体")  # 排除名称中包含“单体”的参数
                    )
                )
                .order_by(BParam.para_code)
            )
            results = session.exec(statement).all()
            self.logger.info(f"查询到 {len(results)} 个相关参数: {[p.para_name for p in results]}")
            return list(results)

    async def query_time_series_data(self, query_condition: ParamDataQueryConditionDTO) -> dict | None:
        """
        根据查询条件获取参数的时间序列数据

        Args:
            query_condition: 查询条件DTO

        Returns:
            包含参数数据的字典，失败则返回None
        """
        param_count = len(query_condition.param_ids) if query_condition.param_ids else '所有'
        self.logger.info(f"正在查询 {param_count} 个参数的数据...")
        try:
            param_data_dict = await self.satellite_service.query_param_data_for_echarts(query_condition)
            if not param_data_dict:
                self.logger.error("未能获取到任何参数数据。")
                return None
            self.logger.info(f"成功获取 {len(param_data_dict)} 个参数的时间序列数据。")
            return param_data_dict
        except Exception as e:
            self.logger.error(f"查询参数数据时出错: {e}")
            return None

    async def analyze_and_plot_degradation(self, satellite_id: int, params: list[BParam], time_range: list[str]):
        """
        执行分析、模型训练、预测和绘图

        Args:
            satellite_id: 卫星ID
            params: 要分析的BParam模型对象列表
            time_range: 时间范围
        """
        if not params:
            self.logger.warning("未提供任何参数进行分析。")
            return

        # 1. 构建查询条件
        param_ids = [str(p.id) for p in params if p.id]
        query_condition = ParamDataQueryConditionDTO(
            satellite_id=satellite_id,
            param_ids=param_ids,
            param_types=[TelemetryTypeEnum.REALTIME, TelemetryTypeEnum.CAN_REALTIME],
            time_type=TimeTypeEnum.SATELLITE_TIME,
            search_time_range=time_range,
            accurate_satellite_time=False,
            show_instruction_info=False
        )

        # 1. 使用 TLE Service 计算精确的轨道周期
        with Session(engine) as db_session:
            orbital_period_minutes = self.tle_service.calculate_orbital_period_from_tle(
                db=db_session,
                satellite_id=satellite_id,
                time_range=time_range
            )

        if not orbital_period_minutes:
            self.logger.error("无法从TLE获取轨道周期，终止分析。")
            return

        orbital_period_days = orbital_period_minutes / (24 * 60)

        # 2. 查询数据
        param_data_dict = await self.query_time_series_data(query_condition)
        if not param_data_dict:
            return

        # 3. 为每个参数进行Prophet分析和绘图
        for param_id, param_info in param_data_dict.items():
            param_model = BParam.model_validate(param_info['param'])
            data_list = param_info['data_list']

            # DataFrame preparation
            df = pd.DataFrame({
                'ds': [d.satellite_time for d in data_list],
                'y': [d.param_value for d in data_list]
            }).dropna()

            if len(df) < 50:  # 需要足够数据进行划分
                self.logger.warning(f"参数 '{param_model.para_name}' 数据点过少({len(df)})，无法进行训练/测试集划分。")
                continue

            # 1. 划分训练集和测试集 (80/20)
            split_index = int(len(df) * 0.8)
            df_train = df.iloc[:split_index]
            df_test = df.iloc[split_index:]
            self.logger.info(f"数据已划分为: {len(df_train)}个训练点, {len(df_test)}个测试点。")

            self.logger.info(
                f"开始为参数 '{param_model.para_name}' 训练 Prophet 模型，使用轨道周期: {orbital_period_minutes:.2f} 分钟")

            # 训练模型 - 使用从TLE计算的精确周期
            model = Prophet(
                yearly_seasonality=False,
                weekly_seasonality=False,
                daily_seasonality=False,
                changepoint_prior_scale=0.01,
                seasonality_prior_scale=10.0,
                seasonality_mode='additive'  # 恢复为更稳定的加法模型
            )

            model.add_seasonality(name='orbital_period', period=orbital_period_days,
                                  fourier_order=10)  # 增加fourier_order以拟合更复杂的形状

            # 2. 仅用训练集进行训练
            self.logger.info(f"开始使用 {len(df_train)} 个训练点进行模型训练...")
            model.fit(df_train)

            # 预测1: 仅对测试集进行预测，用于可视化回测
            self.logger.info("正在对测试集进行预测以供可视化...")
            future_test = df_test[['ds']]
            test_forecast = model.predict(future_test)

            self.logger.info("模型预测完成，正在生成图表...")

            # 可视化: 只显示核心的回测图
            fig = self.create_prophet_visualization(param_model, test_forecast, model, 'orbital_period', df_test)
            fig.show()

    def create_prophet_visualization(self, param: BParam, forecast: pd.DataFrame, model: Prophet, seasonality_name: str,
                                     df_test: pd.DataFrame) -> go.Figure:
        """
        使用Plotly创建简化的回测对比图 (WebGL优化)
        """
        # 2. 修改图表为只包含1行1列
        fig = make_subplots(
            rows=1, cols=1,
            subplot_titles=(["<b>模型回测: 实际值 vs. 预测值</b>"])
        )

        # 绘制模型预测 (测试集)
        fig.add_trace(go.Scattergl(
            x=forecast['ds'], y=forecast['yhat'],
            mode='lines', name='模型预测 (测试集)',
            line=dict(color='blue', width=2)
        ), row=1, col=1)

        # 绘制训练集的实际值
        fig.add_trace(go.Scattergl(
            x=model.history['ds'], y=model.history['y'],
            mode='lines', name='训练集 (实际值)',
            line=dict(color='black')
        ), row=1, col=1)

        # 绘制测试集的实际值，用于对比
        fig.add_trace(go.Scattergl(
            x=df_test['ds'], y=df_test['y'],
            mode='lines', name='测试集 (实际值)',
            line=dict(color='red', dash='dot', width=2)
        ), row=1, col=1)

        # 增加一个垂直分界线
        split_time = df_test['ds'].iloc[0]
        fig.add_vline(x=split_time, line_width=2, line_dash="dash", line_color="green")

        # 3. 移除趋势和周期性子图的绘制代码

        # 更新布局
        fig.update_layout(
            title_text=f"<b>蓄电池电压衰减分析: {param.para_name} ({param.para_code})</b>",
            height=600,  # 调整高度
            showlegend=True,
            legend=dict(orientation="h", yanchor="bottom", y=1.02, xanchor="right", x=1)
        )
        fig.update_yaxes(title_text="电压值", row=1, col=1)
        fig.update_xaxes(title_text="日期", row=1, col=1)

        return fig


async def main():
    """主测试函数"""
    print("=== 蓄电池性能衰减分析测试 ===\n")

    # 1. 初始化应用组件
    print("1. 初始化应用缓存...")
    try:
        initialize_caches()
        print("✅ 缓存初始化成功")
    except Exception as e:
        print(f"❌ 缓存初始化失败: {e}")
        return

    analyzer = BatteryDegradationAnalysis()

    # 2. 查找参数
    print("\n2. 从数据库查询参数...")
    satellite_id = 20
    battery_params = await analyzer.find_battery_voltage_params(satellite_id)

    # 3. 设置时间范围并执行分析
    print("\n3. 分析参数数据...")
    time_range = ["2025-07-19 00:00:00", "2025-07-26 00:00:00"]
    await analyzer.analyze_and_plot_degradation(satellite_id, battery_params, time_range)

    print("\n🎉 分析完成!")


if __name__ == "__main__":
    import plotly.io as pio

    pio.renderers.default = 'browser'
    asyncio.run(main())
