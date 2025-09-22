"""
基于tigramite的因果发现数据模型
用于时间序列参数因果关系分析
"""

from typing import List, Optional, Dict, Any, Union
from pydantic import BaseModel, Field
from datetime import datetime
from enum import Enum


class RelationshipType(str, Enum):
    """关系类型枚举"""
    CAUSAL = "causal"  # 因果关系
    CORRELATION = "correlation"  # 相关关系
    NONE = "none"  # 无关系


class EdgeType(str, Enum):
    """边类型枚举"""
    DIRECTED = "directed"  # 有向边
    UNDIRECTED = "undirected"  # 无向边


# 独立性检验类型已移除，直接使用最适合的ParCorr方法


class CausalRelationship(BaseModel):
    """因果关系模型"""
    
    source: str = Field(description="源参数代码")
    target: str = Field(description="目标参数代码")
    relationship_type: RelationshipType = Field(description="关系类型")
    confidence: float = Field(ge=0.0, le=1.0, description="置信度，0-1之间")
    p_value: Optional[float] = Field(default=None, ge=0.0, le=1.0, description="统计显著性p值")
    correlation: Optional[float] = Field(default=None, description="相关系数")
    lag: Optional[int] = Field(default=None, ge=0, description="时间滞后")
    strength: Optional[float] = Field(default=None, ge=0.0, le=1.0, description="关系强度")
    description: Optional[str] = Field(default=None, description="关系描述")


class CausalDiscoveryRequest(BaseModel):
    """因果发现请求模型"""
    
    satellite_id: int = Field(description="卫星ID")
    parameter_codes: Optional[List[str]] = Field(default=None, description="指定要分析的参数代码列表，为空则分析所有参数")
    alpha: float = Field(default=0.05, ge=0.01, le=0.5, description="显著性水平")
    min_data_points: int = Field(default=100, ge=10, description="最小数据点数要求")
    time_range_days: Optional[int] = Field(default=None, description="时间范围（天数）")
    max_lag: Optional[int] = Field(default=None, ge=1, le=20, description="最大滞后期")
    # 独立性检验方法已固定为ParCorr，无需用户选择
    verbosity: int = Field(default=1, ge=0, le=3, description="详细程度")


class CausalDiscoveryResponse(BaseModel):
    """因果发现响应模型"""
    
    analysis_id: str = Field(description="分析ID")
    satellite_id: int = Field(description="卫星ID")
    analyzed_parameters: List[str] = Field(description="分析的参数列表")
    relationships: List[CausalRelationship] = Field(description="发现的因果关系")
    graph_image_path: Optional[str] = Field(default=None, description="关系图保存路径")
    analysis_summary: str = Field(description="分析摘要")
    data_quality_score: float = Field(ge=0.0, le=1.0, description="数据质量评分")
    analysis_time: datetime = Field(description="分析时间")
    algorithm_used: str = Field(default="PCMCIplus", description="使用的算法")
    total_data_points: int = Field(description="使用的数据点总数")
    max_lag_used: int = Field(description="实际使用的最大滞后期")
    independence_test_used: str = Field(description="使用的独立性检验方法")


class DataQualityReport(BaseModel):
    """数据质量报告模型"""
    
    total_points: int = Field(description="总数据点数")
    missing_ratio: float = Field(ge=0.0, le=1.0, description="缺失值比例")
    outlier_ratio: float = Field(ge=0.0, le=1.0, description="异常值比例")
    time_consistency: float = Field(ge=0.0, le=1.0, description="时间一致性评分")
    value_range_validity: float = Field(ge=0.0, le=1.0, description="数值范围有效性评分")
    overall_score: float = Field(ge=0.0, le=1.0, description="总体质量评分")
    stationarity_score: Optional[float] = Field(default=None, ge=0.0, le=1.0, description="平稳性评分")


class CausalGraphNode(BaseModel):
    """因果图节点模型"""
    
    parameter_code: str = Field(description="参数代码")
    parameter_name: str = Field(description="参数名称")
    node_type: str = Field(default="parameter", description="节点类型")
    centrality: Optional[float] = Field(default=None, description="节点中心性")


class CausalGraphEdge(BaseModel):
    """因果图边模型"""
    
    source: str = Field(description="源节点参数代码")
    target: str = Field(description="目标节点参数代码")
    edge_type: EdgeType = Field(description="边类型")
    strength: float = Field(ge=0.0, le=1.0, description="关系强度")
    confidence: float = Field(ge=0.0, le=1.0, description="置信度")
    p_value: Optional[float] = Field(default=None, description="p值")
    lag: Optional[int] = Field(default=None, description="时间滞后")


class CausalGraph(BaseModel):
    """因果图模型"""
    
    nodes: List[CausalGraphNode] = Field(description="节点列表")
    edges: List[CausalGraphEdge] = Field(description="边列表")
    graph_metadata: Dict[str, Any] = Field(description="图元数据")


class ParameterDataPoint(BaseModel):
    """参数数据点模型"""
    
    timestamp: datetime = Field(description="时间戳")
    parameter_code: str = Field(description="参数代码")
    value: float = Field(description="参数值")
    unit: Optional[str] = Field(default=None, description="单位")


class TigramiteConfig(BaseModel):
    """tigramite配置模型"""
    
    tau_max: int = Field(default=5, ge=1, le=20, description="最大滞后期")
    pc_alpha: float = Field(default=0.05, ge=0.01, le=0.5, description="PC算法显著性水平")
    alpha_level: float = Field(default=0.05, ge=0.01, le=0.5, description="独立性检验显著性水平")
    fdr_method: str = Field(default="fdr_bh", description="多重检验校正方法")
    # 独立性检验方法已固定为ParCorr，无需用户选择
    verbosity: int = Field(default=1, ge=0, le=3, description="详细程度")


class CausalAnalysisResult(BaseModel):
    """因果分析结果模型"""
    
    graph: List[List[int]] = Field(description="因果图邻接矩阵")
    p_matrix: List[List[float]] = Field(description="p值矩阵")
    val_matrix: List[List[float]] = Field(description="相关系数矩阵")
    conf_matrix: Optional[List[List[float]]] = Field(default=None, description="置信度矩阵")
    lag_matrix: Optional[List[List[int]]] = Field(default=None, description="滞后矩阵")
    analysis_metadata: Dict[str, Any] = Field(description="分析元数据")
