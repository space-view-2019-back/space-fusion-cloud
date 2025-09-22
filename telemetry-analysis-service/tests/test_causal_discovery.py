"""
基于tigramite的因果发现功能测试
测试时间序列参数因果关系分析功能
"""

import asyncio
import logging
import os
import sys
from typing import Dict, Any, List

import pandas as pd
from sqlmodel import Session, select

# 添加项目根目录到Python路径
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from core.cache import initialize_caches
from core.database import engine
from models.b_param import BParam
from schemas.causal_discovery import (
    CausalDiscoveryRequest,
    RelationshipType
)
from schemas.satellite_telemetry import (
    ParamDataQueryConditionDTO,
    TelemetryTypeEnum,
    TimeTypeEnum
)
from services.causal_discovery_service import CausalDiscoveryService
from services.param_data_service import ParamDataService


class TigramiteCausalDiscoveryTestService:
    """
    基于tigramite的因果发现测试服务
    
    该服务使用真实数据执行因果发现分析：
    - 从数据库获取参数定义
    - 通过API获取历史遥测数据
    - 使用tigramite PCMCI算法分析参数因果关系
    - 生成分析报告和可视化结果
    """

    def __init__(self):
        """初始化因果发现测试服务"""
        self.param_data_service = ParamDataService()

        # 日志记录器
        self.logger = logging.getLogger("TigramiteCausalDiscoveryTestService")

        # 分析结果存储
        self.analysis_results: Dict[str, Any] = {}

    async def analyze_satellite_causal_relationships(self,
                                                     satellite_id: int,
                                                     query_condition: ParamDataQueryConditionDTO,
                                                     alpha: float = 0.05) -> Dict[str, Any]:
        """
        分析卫星参数间的因果关系
        
        Args:
            satellite_id: 卫星ID
            query_condition: 查询条件
            independence_test: 独立性检验方法
            alpha: 显著性水平
            
        Returns:
            分析结果字典
        """
        self.logger.info(f"开始分析卫星 {satellite_id} 的参数因果关系 (使用tigramite)")

        # 1. 查询参数数据
        try:
            param_data_dict = await self.param_data_service.query_param_data_for_echarts(query_condition)
            if not param_data_dict:
                return {"error": "未获取到参数数据"}

            self.logger.info(f"成功获取 {len(param_data_dict)} 个参数的数据")

        except Exception as e:
            self.logger.error(f"查询参数数据失败: {e}")
            return {"error": f"查询参数数据失败: {e}"}

        # 2. 使用所有参数进行因果分析
        all_params_data = list(param_data_dict.values())

        self.logger.info(f"使用所有 {len(all_params_data)} 个参数进行因果分析")

        if len(all_params_data) < 2:
            return {"error": "参数数量不足，需要至少2个参数进行因果分析"}

        # 3. 准备因果发现分析数据
        try:
            analysis_data = self._prepare_causal_analysis_data(all_params_data)
            if analysis_data is None:
                return {"error": "数据准备失败"}

            self.logger.info(f"成功准备分析数据，共 {len(analysis_data)} 个数据点")

        except Exception as e:
            self.logger.error(f"准备分析数据失败: {e}")
            return {"error": f"准备分析数据失败: {e}"}

        # 4. 执行tigramite因果发现分析
        try:
            with Session(engine) as session:
                causal_service = CausalDiscoveryService(session)

                # 创建分析请求
                request = CausalDiscoveryRequest(
                    satellite_id=satellite_id,
                    parameter_codes=[p['param'].para_code for p in all_params_data],
                    alpha=alpha,
                    min_data_points=50,  # 降低最小数据点要求
                    time_range_days=7,
                    max_lag=5,  # 设置最大滞后期
                    verbosity=1
                )

                # 使用真实数据执行分析
                result = causal_service.discover_causal_relationships_with_data(request, analysis_data)

                self.logger.info(f"tigramite因果发现分析完成，发现 {len(result.relationships)} 个关联关系")

        except Exception as e:
            self.logger.error(f"tigramite因果发现分析失败: {e}")
            return {"error": f"tigramite因果发现分析失败: {e}"}

        # 5. 构建分析结果
        analysis_results = {
            'satellite_id': satellite_id,
            'query_condition': query_condition.to_java_dict(),
            'causal_analysis': {
                'analysis_id': result.analysis_id,
                'analyzed_parameters': result.analyzed_parameters,
                'relationships': result.relationships,
                'data_quality_score': result.data_quality_score,
                'total_data_points': result.total_data_points,
                'analysis_summary': result.analysis_summary,
                'graph_image_path': result.graph_image_path,
                'algorithm_used': result.algorithm_used,
                'max_lag_used': result.max_lag_used,
                'independence_test_used': result.independence_test_used
            },
            'data_preparation': {
                'total_params_available': len(param_data_dict),
                'params_analyzed': len(all_params_data),
                'data_points_used': len(analysis_data)
            }
        }

        # 存储结果
        self.analysis_results[str(satellite_id)] = analysis_results

        self.logger.info(f"完成tigramite因果发现分析，共分析 {len(all_params_data)} 个参数")

        return analysis_results

    def _prepare_causal_analysis_data(self, params_data: List[Dict[str, Any]]) -> pd.DataFrame:
        """
        准备因果分析数据 - 使用pandas功能进行高效对齐 (优化版)
        
        Args:
            params_data: 参数数据列表
            
        Returns:
            准备好的DataFrame
        """
        if not params_data:
            return None

        series_list = []
        for param_info in params_data:
            param = param_info['param']

            # 提取有效的时间戳和值
            timestamps = [d.satellite_time for d in param_info['data_list']
                          if d.satellite_time is not None and d.param_value is not None]
            values = [d.param_value for d in param_info['data_list']
                      if d.satellite_time is not None and d.param_value is not None]

            if not timestamps:
                continue

            # 创建时间序列，自动处理重复时间戳
            s = pd.Series(values, index=pd.to_datetime(timestamps), name=param.para_code)
            s = s[~s.index.duplicated(keep='first')]  # 保留第一个值，移除重复时间戳
            series_list.append(s)

        if not series_list:
            return None

        # 使用pandas的concat进行时间对齐，自动处理缺失值
        df = pd.concat(series_list, axis=1).sort_index()

        print(f"原始DataFrame形状 (对齐后): {df.shape}")
        print(f"原始DataFrame NaN数量: {df.isnull().sum().sum()}")

        # 不再使用ffill和bfill，让服务层处理缺失值
        # 这样可以避免引入虚假的时间依赖性
        print("保留缺失值，让服务层智能处理...")

        # 移除全为NaN的列
        df = df.dropna(axis=1, how='all')

        print(f"填充后DataFrame形状: {df.shape}")
        print(f"填充后DataFrame NaN数量: {df.isnull().sum().sum()}")

        # 打印数据统计信息
        print("数据统计信息:")
        for col in df.columns:
            print(
                f"  {col}: 均值={df[col].mean():.4f}, 标准差={df[col].std():.4f}, 范围=[{df[col].min():.4f}, {df[col].max():.4f}]")

        # 返回时去掉时间索引，因为tigramite不需要它
        return df.reset_index(drop=True)

    def generate_causal_analysis_report(self, analysis_results: Dict[str, Any]) -> str:
        """
        生成因果分析报告
        
        Args:
            analysis_results: 分析结果
            
        Returns:
            文本报告
        """
        report_lines = []

        # 报告头部
        report_lines.append("=" * 80)
        report_lines.append("基于tigramite的参数因果关系发现分析报告")
        report_lines.append("=" * 80)

        # 基本信息
        satellite_id = analysis_results['satellite_id']
        causal_analysis = analysis_results['causal_analysis']
        data_prep = analysis_results['data_preparation']

        report_lines.append(f"\n基本信息:")
        report_lines.append(f"  - 卫星ID: {satellite_id}")
        report_lines.append(f"  - 可用参数总数: {data_prep['total_params_available']}")
        report_lines.append(f"  - 参与分析参数数: {data_prep['params_analyzed']}")
        report_lines.append(f"  - 使用数据点数: {data_prep['data_points_used']}")

        # 算法信息
        report_lines.append(f"\n算法信息:")
        report_lines.append(f"  - 使用算法: {causal_analysis['algorithm_used']}")
        report_lines.append(f"  - 独立性检验: {causal_analysis['independence_test_used']}")
        report_lines.append(f"  - 最大滞后期: {causal_analysis['max_lag_used']}")

        # 数据质量
        report_lines.append(f"\n数据质量:")
        report_lines.append(f"  - 数据质量评分: {causal_analysis['data_quality_score']:.2f}")
        quality_level = "优秀" if causal_analysis['data_quality_score'] > 0.8 else "良好" if causal_analysis[
                                                                                                 'data_quality_score'] > 0.6 else "一般"
        report_lines.append(f"  - 质量等级: {quality_level}")

        # 分析的参数
        report_lines.append(f"\n分析的参数:")
        for i, param_code in enumerate(causal_analysis['analyzed_parameters'], 1):
            report_lines.append(f"  {i}. {param_code}")

        # 发现的关联关系
        relationships = causal_analysis['relationships']
        report_lines.append(f"\n发现的关联关系 ({len(relationships)} 个):")

        if relationships:
            # 按关系类型分组
            causal_rels = [r for r in relationships if r.relationship_type == RelationshipType.CAUSAL]
            correlation_rels = [r for r in relationships if r.relationship_type == RelationshipType.CORRELATION]

            if causal_rels:
                report_lines.append(f"\n  因果关系 ({len(causal_rels)} 个):")
                for rel in causal_rels:
                    report_lines.append(f"    - {rel.source} -> {rel.target}")
                    report_lines.append(f"      置信度: {rel.confidence:.2f}")
                    report_lines.append(f"      p值: {rel.p_value:.4f}")
                    report_lines.append(f"      相关系数: {rel.correlation:.4f}")
                    report_lines.append(f"      描述: {rel.description}")
                    report_lines.append("")

            if correlation_rels:
                report_lines.append(f"\n  相关关系 ({len(correlation_rels)} 个):")
                for rel in correlation_rels:
                    report_lines.append(f"    - {rel.source} <-> {rel.target}")
                    report_lines.append(f"      置信度: {rel.confidence:.2f}")
                    report_lines.append(f"      p值: {rel.p_value:.4f}")
                    report_lines.append(f"      相关系数: {rel.correlation:.4f}")
                    report_lines.append(f"      描述: {rel.description}")
                    report_lines.append("")
        else:
            report_lines.append("  未发现明显的关联关系")

        # 分析摘要
        report_lines.append(f"\n分析摘要:")
        report_lines.append(causal_analysis['analysis_summary'])

        # 图表信息
        if causal_analysis['graph_image_path']:
            report_lines.append(f"\n可视化结果:")
            report_lines.append(f"  - 关系图已保存到: {causal_analysis['graph_image_path']}")
            report_lines.append(f"  - 请打开该图片查看参数之间的关联性可视化结果")

        return "\n".join(report_lines)

    def get_analysis_statistics(self) -> Dict[str, Any]:
        """获取分析统计信息"""
        total_analyses = len(self.analysis_results)

        if total_analyses == 0:
            return {"total_analyses": 0}

        # 统计所有分析的关系数量
        total_relationships = 0
        causal_relationships = 0
        correlation_relationships = 0

        for analysis in self.analysis_results.values():
            relationships = analysis['causal_analysis']['relationships']
            total_relationships += len(relationships)
            causal_relationships += len([r for r in relationships if r.relationship_type == RelationshipType.CAUSAL])
            correlation_relationships += len(
                [r for r in relationships if r.relationship_type == RelationshipType.CORRELATION])

        return {
            "total_analyses": total_analyses,
            "total_relationships": total_relationships,
            "causal_relationships": causal_relationships,
            "correlation_relationships": correlation_relationships,
            "average_relationships_per_analysis": total_relationships / total_analyses if total_analyses > 0 else 0
        }



async def main():
    """主测试函数"""
    print("=== 基于tigramite的因果发现功能测试 ===\n")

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

    # 2. 初始化tigramite因果发现测试服务
    print("2. 初始化tigramite因果发现测试服务...")
    causal_service = TigramiteCausalDiscoveryTestService()
    print("✅ tigramite因果发现测试服务初始化成功")

    # 3. 构建查询条件
    print("3. 构建查询条件...")
    satellite_id = 20

    # 从数据库获取参数列表
    with Session(engine) as session:
        statement = (
            select(BParam)
            .where(BParam.satellite_id == satellite_id)
            # .where(
            #     BParam.pkg_id.in_([1632985252131504130, 1632985252135698441, 1632985252135698453, 1632985252135698437]))
            .where(BParam.pkg_id.in_([1632985252131504130, 1632985252135698441]))
            .order_by(BParam.para_code)
        )
        results = session.exec(statement)
        all_params = list(results.all())

    print(f"✅ 从数据库获取 {len(all_params)} 个参数")

    # 使用所有参数进行分析，限制数量以避免分析时间过长
    selected_params = all_params

    print(f"✅ 选择 {len(selected_params)} 个参数进行因果分析")

    # 构建查询条件
    param_ids = [str(p.id) for p in selected_params if p.id]
    query_condition = ParamDataQueryConditionDTO(
        satellite_id=satellite_id,
        param_ids=param_ids,
        param_types=[TelemetryTypeEnum.REALTIME],
        time_type=TimeTypeEnum.SATELLITE_TIME,
        search_time_range=[
            "2025-09-20 00:00:00",
            "2025-09-21 00:00:00"
        ],
        accurate_satellite_time=False,
        show_instruction_info=False
    )

    # 4. 执行tigramite因果发现分析
    print("4. 执行tigramite因果发现分析...")
    try:
        analysis_results = await causal_service.analyze_satellite_causal_relationships(
            satellite_id=satellite_id,
            query_condition=query_condition,
            alpha=0.05
        )

        if "error" in analysis_results:
            print(f"❌ 分析失败: {analysis_results['error']}")
            return

        print("✅ tigramite因果发现分析完成")

        # 5. 生成分析报告
        print("5. 生成分析报告...")
        report = causal_service.generate_causal_analysis_report(analysis_results)
        print(report)

        # 6. 显示统计信息
        print("6. 分析统计信息:")
        stats = causal_service.get_analysis_statistics()
        print(f"  - 总关联关系数: {stats['total_relationships']}")
        print(f"  - 因果关系数: {stats['causal_relationships']}")
        print(f"  - 相关关系数: {stats['correlation_relationships']}")


    except Exception as e:
        print(f"❌ tigramite因果发现分析过程中发生错误: {e}")
        import traceback
        traceback.print_exc()

    print("\n🎉 基于tigramite的因果发现功能测试完成!")


if __name__ == "__main__":
    asyncio.run(main())
