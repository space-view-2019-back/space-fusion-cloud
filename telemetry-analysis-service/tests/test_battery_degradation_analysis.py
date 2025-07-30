import asyncio
import logging
import os
import sys

# 将项目根目录添加到Python路径中，以解决模块导入问题
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..')))

import pandas as pd
from sqlmodel import Session, select, and_
from scipy.signal import find_peaks
from scipy.stats import linregress
from datetime import datetime, timedelta

# 核心依赖
from core.cache import initialize_caches
from core.database import engine
from models.b_param import BParam
from schemas.satellite_telemetry import ParamDataQueryConditionDTO, TelemetryTypeEnum, TimeTypeEnum
from services.satellite_manager_service import SatelliteManagementSystemService
from services.tle_service import TleService

# 可视化依赖（仅在需要时导入）
try:
    import plotly.graph_objects as go
    VISUALIZATION_AVAILABLE = True
except ImportError:
    VISUALIZATION_AVAILABLE = False
    print("⚠️ 可视化依赖未安装，将仅使用简化分析方法")


class BatteryDegradationAnalysis:
    """
    蓄电池性能衰减分析服务

    该服务专门用于检测卫星蓄电池电压等关键参数的长期衰减趋势。
    通过直接检测轨道周期性波谷并进行线性回归分析，可以清晰地识别出：
    - 由轨道周期（充放电）引起的固定周期性波谷。
    - 由电池老化引起的波谷电压缓慢下降的长期趋势。
    
    支持两种分析方法：
    1. 简化方法：直接波谷检测 + 线性回归（推荐）
    2. 完整方法：波谷检测 + 移动平均趋势 + 可视化（可选）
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
                        ~BParam.para_name.contains("单体")  # 排除名称中包含"单体"的参数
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



    async def analyze_and_plot_degradation(self, satellite_id: int, params: list[BParam], time_range: list[str], enable_visualization: bool = True):
        """
        分析并绘制蓄电池趋势（不使用Prophet）
        
        Args:
            satellite_id: 卫星ID
            params: 蓄电池参数列表
            time_range: 分析的时间范围
            enable_visualization: 是否启用可视化
        """
        if not params:
            self.logger.warning("未提供任何参数进行分析。")
            return

        # 1. 获取指定时间范围内的所有数据
        query = ParamDataQueryConditionDTO(
            satellite_id=satellite_id, 
            param_ids=[str(p.id) for p in params if p.id],
            param_types=[TelemetryTypeEnum.CAN_REALTIME],
            time_type=TimeTypeEnum.SATELLITE_TIME, 
            search_time_range=time_range,
            accurate_satellite_time=False, 
            show_instruction_info=False
        )
        
        self.logger.info(f"查询时间范围: {time_range[0]} 到 {time_range[1]}")
        data_dict = await self.query_time_series_data(query)
        if not data_dict:
            return

        # 2. 使用 TLE Service 计算精确的轨道周期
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
        self.logger.info(f"计算得到轨道周期: {orbital_period_minutes:.2f} 分钟 ({orbital_period_days:.6f} 天)")

        # 循环处理每个参数
        for param_id, param_info in data_dict.items():
            param_model = BParam.model_validate(param_info['param'])

            # 增加健壮性检查：确保data_list存在且不为空
            if not param_info.get('data_list'):
                self.logger.warning(
                    f"参数 '{param_model.para_name}' (ID: {param_id}) 在指定时间范围内没有返回任何数据点，已跳过。")
                continue

            # 从BParamData对象列表中提取时间和值
            time_value_pairs = []
            for b_param_data in param_info['data_list']:
                if b_param_data.satellite_time and b_param_data.param_value is not None:
                    time_value_pairs.append([b_param_data.satellite_time, b_param_data.param_value])
            
            df = pd.DataFrame(time_value_pairs, columns=['ds', 'y'])

            # 检查DataFrame是否为空
            if df.empty:
                self.logger.warning(f"为参数 '{param_model.para_name}' (ID: {param_id}) 创建的DataFrame为空，已跳过。")
                continue

            # 清理包含空值的行
            df = df.dropna()
            
            # 提高数据量要求：至少需要10个轨道周期的数据点
            min_required_points = max(500, int(orbital_period_days * 24 * 10))  # 最少500个点或10个轨道周期
            if len(df) < min_required_points:
                self.logger.warning(
                    f"参数 '{param_model.para_name}' 数据点过少({len(df)})，需要至少{min_required_points}个点。")
                continue

            self.logger.info(f"开始分析参数: {param_model.para_name}，数据点数量: {len(df)}")

            # 3. 可视化：显示原始数据和检测到的波谷
            if enable_visualization and VISUALIZATION_AVAILABLE:
                fig = self.create_simplified_trough_visualization(param_model, df, orbital_period_days)
                fig.show()
            elif not enable_visualization:
                print("可视化已禁用，跳过可视化步骤。")
            else:
                print("可视化依赖未安装，跳过可视化步骤。")

            # 4. 定量分析：对原始数据进行波谷检测和趋势分析
            result = self._detect_troughs_and_analyze(df, orbital_period_minutes, param_model.para_name)
            if result:
                self._print_decay_analysis_result(result, param_model.para_name)

    async def simple_battery_decay_analysis(self, satellite_id: int, params: list[BParam], time_range: list[str]):
        """
        简化的蓄电池衰减分析：直接检测波谷 + 线性回归，不使用Prophet
        
        Args:
            satellite_id: 卫星ID
            params: 蓄电池参数列表
            time_range: 分析的时间范围
        """
        if not params:
            self.logger.warning("未提供任何参数进行分析。")
            return

        # 1. 获取数据
        query = ParamDataQueryConditionDTO(
            satellite_id=satellite_id, 
            param_ids=[str(p.id) for p in params if p.id],
            param_types=[TelemetryTypeEnum.CAN_REALTIME],
            time_type=TimeTypeEnum.SATELLITE_TIME, 
            search_time_range=time_range,
            accurate_satellite_time=False, 
            show_instruction_info=False
        )
        
        self.logger.info(f"查询时间范围: {time_range[0]} 到 {time_range[1]}")
        data_dict = await self.query_time_series_data(query)
        if not data_dict:
            return

        # 2. 获取轨道周期
        with Session(engine) as db_session:
            orbital_period_minutes = self.tle_service.calculate_orbital_period_from_tle(
                db=db_session,
                satellite_id=satellite_id,
                time_range=time_range
            )

        if not orbital_period_minutes:
            self.logger.error("无法从TLE获取轨道周期，终止分析。")
            return

        self.logger.info(f"轨道周期: {orbital_period_minutes:.2f} 分钟")

        # 3. 处理每个参数
        for param_id, param_info in data_dict.items():
            param_model = BParam.model_validate(param_info['param'])

            if not param_info.get('data_list'):
                self.logger.warning(f"参数 '{param_model.para_name}' 无数据，已跳过。")
                continue

            # 提取时间和值
            time_value_pairs = []
            for b_param_data in param_info['data_list']:
                if b_param_data.satellite_time and b_param_data.param_value is not None:
                    time_value_pairs.append([b_param_data.satellite_time, b_param_data.param_value])
            
            if len(time_value_pairs) < 100:
                self.logger.warning(f"参数 '{param_model.para_name}' 数据点过少({len(time_value_pairs)})，已跳过。")
                continue

            df = pd.DataFrame(time_value_pairs, columns=['ds', 'y'])
            df = df.dropna()
            
            self.logger.info(f"\n🔋 分析参数: {param_model.para_name}")
            self.logger.info(f"数据点数量: {len(df)}")
            
            # 4. 直接检测波谷
            result = self._detect_troughs_and_analyze(df, orbital_period_minutes, param_model.para_name)
            
            if result:
                self._print_decay_analysis_result(result, param_model.para_name)

    def _detect_troughs_and_analyze(self, df: pd.DataFrame, orbital_period_minutes: float, param_name: str) -> dict:
        """
        检测波谷并进行线性回归分析
        
        Args:
            df: 包含 'ds' 和 'y' 的DataFrame
            orbital_period_minutes: 轨道周期（分钟）
            param_name: 参数名称
            
        Returns:
            分析结果字典
        """
        # 1. 计算采样间隔
        if len(df) >= 2:
            time_diff_minutes = (df['ds'].iloc[1] - df['ds'].iloc[0]).total_seconds() / 60
            min_distance_points = int(orbital_period_minutes / time_diff_minutes * 0.9)  # 90%轨道周期
            min_distance_points = max(min_distance_points, 5)
        else:
            return None
            
        # 2. 检测波谷
        indices, properties = find_peaks(
            -df['y'].values,  # 对负值找峰相当于找谷
            distance=min_distance_points,
            prominence=df['y'].std() * 0.3,  # 显著性要求
            height=-df['y'].quantile(0.25)   # 只检测最低的25%数据点
        )
        
        if len(indices) < 10:  # 至少需要10个波谷进行可靠分析
            self.logger.warning(f"检测到的波谷数量不足({len(indices)})，无法进行可靠分析。")
            return None
            
        # 3. 提取波谷数据（无异常值过滤）
        trough_data = df.iloc[indices].copy()
        
        # 4. 线性回归分析
        time_delta_days = (trough_data['ds'] - trough_data['ds'].min()).dt.total_seconds() / (24 * 60 * 60)
        slope, intercept, r_value, p_value, std_err = linregress(time_delta_days, trough_data['y'])
        
        # 5. 计算时间跨度和波谷密度
        total_days = (df['ds'].iloc[-1] - df['ds'].iloc[0]).days
        expected_troughs = total_days * 24 * 60 / orbital_period_minutes
        detection_rate = len(trough_data) / expected_troughs if expected_troughs > 0 else 0
        
        return {
            'total_troughs': len(trough_data),
            'total_days': total_days,
            'expected_troughs': expected_troughs,
            'detection_rate': detection_rate,
            'slope': slope,
            'intercept': intercept,
            'r_value': r_value,
            'p_value': p_value,
            'voltage_range': trough_data['y'].max() - trough_data['y'].min(),
            'voltage_std': trough_data['y'].std(),
            'voltage_mean': trough_data['y'].mean()
        }

    def _print_decay_analysis_result(self, result: dict, param_name: str):
        """打印衰减分析结果"""
        print("=" * 60)
        print(f"🔋 {param_name} - 蓄电池衰减分析结果")
        print("=" * 60)
        
        print(f"📊 数据统计:")
        print(f"   分析时间跨度: {result['total_days']} 天")
        print(f"   检测到的波谷: {result['total_troughs']} 个")
        print(f"   预期波谷数量: {result['expected_troughs']:.0f} 个")
        print(f"   检测率: {result['detection_rate']:.1%}")
        
        print(f"\n⚡ 电压统计:")
        print(f"   平均电压: {result['voltage_mean']:.6f} V")
        print(f"   电压波动: {result['voltage_std']:.6f} V")
        print(f"   电压范围: {result['voltage_range']:.6f} V")
        
        # 趋势分析
        monthly_change = result['slope'] * 30
        yearly_change = result['slope'] * 365
        
        print(f"\n📈 趋势分析:")
        print(f"   斜率: {result['slope']:.8f} V/天")
        print(f"   月均变化: {monthly_change:.6f} V/月")
        print(f"   年度变化: {yearly_change:.6f} V/年")
        print(f"   相关系数 R²: {result['r_value']**2:.4f}")
        print(f"   统计显著性: p = {result['p_value']:.6f}")
        
        # 结论
        print(f"\n🎯 分析结论:")
        if result['p_value'] > 0.05:
            print("   📊 统计显著性不足，趋势可能由随机波动引起")
        elif result['slope'] < 0:
            abs_monthly = abs(monthly_change)
            if abs_monthly > 0.05:
                severity = "严重"
                emoji = "🚨"
            elif abs_monthly > 0.01:
                severity = "明显"
                emoji = "⚠️"
            else:
                severity = "轻微"
                emoji = "🔍"
            print(f"   {emoji} 检测到{severity}电池衰减: {abs_monthly:.6f} V/月")
        else:
            print("   ✅ 电压呈上升或稳定趋势，未检测到衰减")
            
        print("=" * 60)

    def create_simplified_trough_visualization(self, param: BParam, df: pd.DataFrame,
                                               orbital_period_days: float) -> go.Figure:
        """
        创建简化的图表，显示原始数据和检测到的实际波谷
        
        Args:
            param: 参数模型
            df: 包含 'ds' 和 'y' 的原始DataFrame
            orbital_period_days: 轨道周期（天）
        """
        # 1. 动态计算数据采样间隔
        orbital_period_minutes = orbital_period_days * 24 * 60
        if len(df) >= 2:
            # 计算实际的时间间隔（分钟）
            time_diff = (df['ds'].iloc[1] - df['ds'].iloc[0]).total_seconds() / 60
            self.logger.info(f"检测到数据采样间隔: {time_diff:.2f} 分钟")
            
            # 根据轨道周期和实际采样间隔计算最小距离
            min_distance_points = int(orbital_period_minutes / time_diff * 0.8)  # 80%轨道周期
            min_distance_points = max(min_distance_points, 10)  # 至少10个点
            
            self.logger.info(
                f"波谷检测最小间距: {min_distance_points} 个数据点 ({min_distance_points * time_diff:.1f} 分钟)")
        else:
            min_distance_points = 50  # 默认值
            
        # 2. 检测实际波谷
        indices, properties = find_peaks(
            -df['y'], 
            distance=min_distance_points,
            prominence=df['y'].std() * 0.2,
            height=-df['y'].quantile(0.3)
        )
        actual_troughs = df.iloc[indices]
        
        # 3. 验证波谷数量合理性
        if len(df) >= 2:
            total_time_span_minutes = (df['ds'].iloc[-1] - df['ds'].iloc[0]).total_seconds() / 60
            expected_troughs = total_time_span_minutes / orbital_period_minutes
            self.logger.info(f"检测到 {len(actual_troughs)} 个波谷，预期约 {expected_troughs:.1f} 个波谷")
            self.logger.info(
                f"数据时间跨度: {total_time_span_minutes / 60 / 24:.1f} 天，轨道周期: {orbital_period_minutes:.1f} 分钟")
        else:
            self.logger.warning("数据点不足，无法验证波谷数量")

        # 4. 计算简单移动平均线作为趋势参考
        window_size = min(100, len(df) // 10)  # 窗口大小为数据点的1/10，最大100
        if window_size > 5:
            df_trend = df.copy()
            df_trend['trend'] = df_trend['y'].rolling(window=window_size, center=True).mean()
        else:
            df_trend = df.copy()
            df_trend['trend'] = df_trend['y']  # 数据太少，直接使用原始值

        # 5. 创建图表
        fig = go.Figure()
        
        # 绘制原始数据
        fig.add_trace(go.Scattergl(
            x=df['ds'], 
            y=df['y'], 
            mode='lines', 
            name='实际电压值', 
            line=dict(color='black', width=1)
        ))

        # 绘制移动平均趋势线
        fig.add_trace(go.Scattergl(
            x=df_trend['ds'], 
            y=df_trend['trend'], 
            mode='lines', 
            name='移动平均趋势', 
            line=dict(color='green', dash='dot', width=2)
        ))
        
        # 绘制实际找到的波谷点
        if len(actual_troughs) > 0:
            fig.add_trace(go.Scattergl(
                x=actual_troughs['ds'], 
                y=actual_troughs['y'], 
                mode='markers', 
                name=f'检测波谷 ({len(actual_troughs)}个)', 
                marker=dict(color='blue', size=6, symbol='x')
            ))

        # 6. 更新布局
        fig.update_layout(
            title_text=f"<b>蓄电池趋势分析: {param.para_name}</b><br>" +
                        f"<sub>轨道周期: {orbital_period_days * 24 * 60:.1f}分钟, 数据点: {len(df)}</sub>",
            height=700,
            showlegend=True,
            legend=dict(orientation="h", yanchor="bottom", y=1.02, xanchor="right", x=1),
            xaxis_title="时间",
            yaxis_title=f"电压 ({param.para_unit or 'V'})"
        )
        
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

    # 3. 定义分析时间范围 - 使用更长的时间范围以获得可靠结果
    end_date = datetime.now()
    start_date = end_date - timedelta(days=60)  # 2个月
    
    time_range = [
        start_date.strftime("%Y-%m-%d %H:%M:%S"),
        end_date.strftime("%Y-%m-%d %H:%M:%S")
    ]
    
    print(f"分析时间范围: {time_range[0]} 到 {time_range[1]}")
    
    # 4. 选择分析方法和可视化选项
    use_simple_method = False  # 优先使用简化方法
    enable_visualization = True  # 是否启用可视化（需要plotly依赖）
    
    if not VISUALIZATION_AVAILABLE:
        enable_visualization = False
        print("📝 自动禁用可视化（plotly依赖不可用）")
    
    if use_simple_method:
        print("\n3. 使用简化方法进行分析（直接波谷检测 + 线性回归）...")
        await analyzer.simple_battery_decay_analysis(satellite_id, battery_params, time_range)
    else:
        print(f"\n3. 使用完整方法进行分析（可视化={enable_visualization}）...")
        await analyzer.analyze_and_plot_degradation(satellite_id, battery_params, time_range, enable_visualization)

    print("\n🎉 分析完成!")
    
    # 输出方法说明
    if use_simple_method:
        print("\n📝 简化方法特点:")
        print("✅ 直接从原始数据检测波谷")
        print("✅ 对波谷进行线性回归分析")
        print("✅ 快速、准确、无复杂建模")
        print("✅ 计算效率高，适合批量分析")
        print("✅ 适合数据质量良好的场景")
        print("✅ 仅需scipy和pandas依赖")
        print("✅ 无需任何机器学习库")
    else:
        print("\n📝 完整方法特点:")
        print("📊 原始数据波谷检测")
        print("📈 移动平均趋势分析")
        print("🔍 详细的可视化图表（可选）")
        print("📋 适合需要可视化展示的场景")
        print("⚠️ 可视化需要plotly依赖")
        
    print(f"\n🔧 当前配置:")
    print(f"   分析方法: {'简化方法' if use_simple_method else '完整方法'}")
    print(f"   可视化: {'启用' if enable_visualization else '禁用'}")
    print(f"   依赖状态: {'✅ 可视化可用' if VISUALIZATION_AVAILABLE else '❌ 可视化不可用'}")


if __name__ == "__main__":
    # 只在可视化可用时设置plotly渲染器
    if VISUALIZATION_AVAILABLE:
        import plotly.io as pio
        pio.renderers.default = 'browser'
    
    asyncio.run(main())
