"""
参数分类器
根据参数的解析方式(proc_id)和名称进行分类
"""

import logging
from typing import List, Dict, Optional

from rich.console import Console
from rich.table import Table

from models.b_param import BParam, ProcIdEnum
from schemas.health_status_analysis import HealthStatusAnalysis
from schemas.counter_error_analysis import CounterErrorAnalysis
from schemas.time_param_analysis import TimeParamAnalysis
from schemas.param_type_enum import ParamTypeEnum  # noqa: F401  兼容既有引用（routers/tests）
from utils.http_client import HttpClient

logger = logging.getLogger(__name__)


class ParamClassifier:
    """
    参数分类器
    
    根据处理方法(proc_id)和参数名称进行智能分类。
    """

    # 从 ProcIdEnum 动态生成处理方法ID映射
    PROC_ID_MAPPING = {member.value: member.display_name for member in ProcIdEnum}

    # 关键词匹配模式
    # 时间类参数关键词: 用于识别和时间相关的参数, 如GPS时间、时钟周期等
    TIME_KEYWORDS = [
        "时间", "秒值",  "计时", "定时", "时钟", "周期",
        "时标", "时戳",
    ]
    # 内存类参数关键词: 用于识别和内存使用相关的参数
    MEMORY_KEYWORDS = ["内存"]
    # 计数类参数关键词: 用于识别通用的计数器型参数
    COUNTER_KEYWORDS = ["计数", "计次", "次数", "个数", "累计", "累加", "总数"]
    # 健康状态类参数描述关键词: 用于在参数描述中识别表征健康、有效性的状态
    HEALTH_KEYWORDS = ["健康", "不健康", "异常", "正常", "故障", "就绪", "不定位", "有效", "无效", "停机"]
    # 系统类参数关键词: 用于识别系统内部状态或配置参数, 通常对用户意义不大
    SYSTEM_KEYWORDS = [
        "版本", "地址", "指针", "位置", "应用程序", "RAM", "地面站",
        "过境事件", "软件", "程控下卸", "事件",
    ]
    # 无用类参数关键词: 用于识别预留、备用等当前无实际用途的参数
    USELESS_KEYWORDS = ["预留", "备用", "保留"]
    # 通用状态类参数关键词: 用于通过参数名称识别可能的状态参数
    STATUS_KEYWORDS = ["状态", "标志", "结果", "分区", "情况", "错误", "编号", "FLASH", "字节"]
    # 错误计数类参数关键词: 用于识别表示错误或异常事件的计数器
    COUNTER_ERROR_KEYWORDS = ["坏", "错", "无效", "不执行", "错误", "异常", "故障"]

    @classmethod
    def classify_params(cls, params: List[BParam]) -> Dict[int, ParamTypeEnum]:
        """
        对参数列表进行分类，返回分类结果字典；
        同时对健康状态类、错误计数类和时间类参数自动解析准确值、推荐算法并统一回传

        Args:
            params: 待分类的参数列表

        Returns:
            参数ID到分类结果的映射
        """
        logger.info(f"开始对 {len(params)} 个参数进行分类...")
        classification_results: Dict[int, ParamTypeEnum] = {}

        # 在分类循环中同时按类型收集参数，避免二次遍历
        health_status_params: List[BParam] = []
        counter_error_params: List[BParam] = []
        time_params: List[BParam] = []

        for param in params:
            try:
                if param.id is not None:
                    param_type = cls._classify_single_param(param)
                    classification_results[param.id] = param_type

                    # 按类型收集需要算法推荐的参数
                    if param_type == ParamTypeEnum.STATUS_HEALTH:
                        health_status_params.append(param)
                    elif param_type == ParamTypeEnum.COUNTER_ERROR:
                        counter_error_params.append(param)
                    elif param_type == ParamTypeEnum.TIME:
                        time_params.append(param)
            except Exception as e:
                logger.error(f"分类参数 {param.para_code} 时发生错误: {e}")
                if param.id is not None:
                    classification_results[param.id] = ParamTypeEnum.NUMERIC

        # 收集需要回传的参数算法推荐结果
        algorithm_callback_list: List[dict] = []

        if health_status_params:
            logger.info(f"发现 {len(health_status_params)} 个健康状态类参数，开始解析...")
            health_results = cls._analyze_health_status_params(health_status_params)
            algorithm_callback_list.extend(
                cls._serialize_health_status(health_results)
            )

        if counter_error_params:
            logger.info(f"发现 {len(counter_error_params)} 个错误计数类参数，开始解析...")
            counter_error_results = cls._analyze_counter_error_params(counter_error_params)
            algorithm_callback_list.extend(
                cls._serialize_counter_error(counter_error_results)
            )

        if time_params:
            logger.info(f"发现 {len(time_params)} 个时间类参数，开始解析...")
            time_results = cls._analyze_time_params(time_params)
            algorithm_callback_list.extend(
                cls._serialize_time_param(time_results)
            )

        # 统一回传所有需要算法推荐的参数
        if algorithm_callback_list:
            logger.info(f"共 {len(algorithm_callback_list)} 条参数算法推荐结果，统一回传...")
            cls._callback_param_algorithm(algorithm_callback_list)

        logger.info("参数分类完成")
        return classification_results

    @classmethod
    def _classify_single_param(cls, param: BParam) -> ParamTypeEnum:
        """对单个参数进行分类"""
        para_name = param.para_name or ""
        proc_desc = param.proc_desc or ""
        proc_id = param.proc_id
        if isinstance(proc_id, str):
            proc_id = int(proc_id)

        # 优先级 1: 无用类和系统类
        if cls._matches_keywords(para_name, cls.USELESS_KEYWORDS):
            return ParamTypeEnum.USELESS
        if cls._matches_keywords(para_name, cls.SYSTEM_KEYWORDS):
            return ParamTypeEnum.SYSTEM

        # 优先级 2: 根据 proc_id 进行主分类
        if proc_id == ProcIdEnum.DESCRIPTION:  # 描述类型必然是状态类
            return cls._classify_status_subtype(proc_desc)

        if proc_id == ProcIdEnum.DIRECT_READ:  # 直读类型需要根据名称细分
            if cls._matches_keywords(para_name, cls.TIME_KEYWORDS):
                return ParamTypeEnum.TIME
            if cls._matches_keywords(para_name, cls.MEMORY_KEYWORDS):
                return ParamTypeEnum.MEMORY
            if cls._matches_keywords(para_name, cls.COUNTER_KEYWORDS):
                return cls._classify_counter_subtype(para_name)

        # 优先级 3: 对于其他情况，检查是否为无描述状态类
        if cls._matches_keywords(para_name, cls.STATUS_KEYWORDS) and not proc_desc:
            return ParamTypeEnum.STATUS_NO_DESC

        # 优先级 4: 默认返回数值类
        return ParamTypeEnum.NUMERIC

    @classmethod
    def _classify_status_subtype(cls, proc_desc: str) -> ParamTypeEnum:
        """分类状态类的子类型"""
        if not proc_desc:
            return ParamTypeEnum.STATUS_BINARY

        hit_count = sum(1 for kw in cls.HEALTH_KEYWORDS if kw in proc_desc)
        if hit_count >= 2:
            return ParamTypeEnum.STATUS_HEALTH

        # 状态分隔符固定为"|", 根据"|"分割后的状态数量判断是二元还是多元状态
        if "|" in proc_desc:
            status_count = len(proc_desc.split("|"))
            # 恰好为2个状态时,认为是二元状态
            return ParamTypeEnum.STATUS_BINARY if status_count == 2 else ParamTypeEnum.STATUS_MULTI

        # 如果描述中不包含分隔符, 则不属于二元状态, 归为多元状态
        return ParamTypeEnum.STATUS_MULTI

    # 健康状态类"正常值"关键词：用于从枚举值中识别代表正常/健康的状态
    # 匹配时忽略数字前缀（如 "0-健康" 中的 "健康" 部分）
    HEALTH_NORMAL_KEYWORDS = ["健康", "正常", "有效", "就绪", "正常工作"]

    @classmethod
    def _analyze_health_status_params(cls, params: List[BParam]) -> List[HealthStatusAnalysis]:
        """
        解析健康状态类参数，识别准确值并推荐算法

        从 proc_desc 中按 "|" 分隔符提取各状态枚举值，
        从枚举值中识别代表"正常/健康"的状态作为准确值（默认基准值），
        基于描述特征判定推荐的异常检测算法标识。

        proc_desc 格式为带数字前缀的枚举值，如 "0-健康|1-不健康"，
        准确值保留完整格式（含数字前缀）。

        例如: "0-健康|1-不健康" → 准确值为 "0-健康"
              "0-正常|1-异常|2-故障" → 准确值为 "0-正常"

        Args:
            params: 被分类为 STATUS_HEALTH 的参数列表

        Returns:
            健康状态类参数分析结果列表
        """
        results: List[HealthStatusAnalysis] = []

        for param in params:
            proc_desc = param.proc_desc or ""
            # 按 "|" 分隔符提取状态枚举值
            # 格式如 "0-健康|1-不健康"，保留完整值含数字前缀
            status_values = [
                s.strip() for s in proc_desc.split("|") if s.strip()
            ] if "|" in proc_desc else [proc_desc] if proc_desc else []

            # 从枚举值中识别准确值（正常/健康状态）
            accurate_value = cls._determine_accurate_value(status_values)

            # 基于 proc_desc 判定推荐算法
            recommended_algorithm = cls._determine_health_algorithm(proc_desc)

            analysis = HealthStatusAnalysis(
                param_id=param.id,
                para_code=param.para_code,
                para_name=param.para_name,
                param_type=ParamTypeEnum.STATUS_HEALTH,
                accurate_value=accurate_value,
                recommended_algorithm=recommended_algorithm,
                proc_desc=proc_desc,
            )
            results.append(analysis)
            logger.debug(
                f"健康状态类参数 {param.para_code}: "
                f"准确值={accurate_value}, 推荐算法={recommended_algorithm}"
            )

        return results

    @classmethod
    def _determine_accurate_value(cls, status_values: List[str]) -> Optional[str]:
        """
        从状态枚举值中识别代表"正常/健康"的准确值

        proc_desc 格式为 "0-健康|1-不健康"，每个值含数字前缀和描述部分。
        匹配时忽略数字前缀，只对描述部分进行关键词匹配，
        返回完整值（含数字前缀）。

        按优先级顺序匹配正常值关键词，返回第一个匹配的枚举值。
        如果没有关键词命中，默认取枚举值列表的第一个值。

        例如: ["0-健康", "1-不健康"] → "0-健康"
              ["0-正常", "1-异常", "2-故障"] → "0-正常"

        Args:
            status_values: 状态枚举值列表，格式如 ["0-健康", "1-不健康"]

        Returns:
            准确值字符串（含数字前缀）；枚举值为空时返回 None
        """
        if not status_values:
            return None

        # 按 HEALTH_NORMAL_KEYWORDS 优先级顺序逐个匹配
        for keyword in cls.HEALTH_NORMAL_KEYWORDS:
            for value in status_values:
                # 提取描述部分（去掉数字前缀，如 "0-健康" → "健康"）
                desc_part = value.split("-", maxsplit=1)[-1] if "-" in value else value
                if keyword in desc_part:
                    return value

        # 没有关键词命中，默认取第一个枚举值
        logger.info(f"未匹配到正常值关键词，取第一个枚举值作为准确值: {status_values[0]}")
        return status_values[0]

    @classmethod
    def _determine_health_algorithm(cls, proc_desc: str) -> str:
        """
        基于 proc_desc 判定健康状态类参数的推荐算法

        健康状态类参数是离散枚举值，不适合 3σ/IQR/MAD 等连续值算法。
        根据 proc_desc 中描述的状态数量和特征，推荐最适合的算法标识。

        Args:
            proc_desc: 参数的处理描述

        Returns:
            推荐算法标识字符串
        """
        # 目前统一推荐频率统计法，后续可根据描述特征扩展更多算法标识
        return "frequency-statistics"

    @classmethod
    def _serialize_health_status(cls, results: List[HealthStatusAnalysis]) -> List[dict]:
        """将健康状态类分析结果转为可序列化的字典列表"""
        return [
            {
                "paramId": r.param_id,
                "paraCode": r.para_code,
                "paraName": r.para_name,
                "paramType": r.param_type.value,
                "accurateValue": r.accurate_value,
                "recommendedAlgorithm": r.recommended_algorithm,
                "procDesc": r.proc_desc,
            }
            for r in results
        ]

    @classmethod
    def _analyze_counter_error_params(cls, params: List[BParam]) -> List[CounterErrorAnalysis]:
        """
        解析错误计数类参数，推荐算法并给出基准值

        错误计数类参数是数值型计数器，正常情况下值应趋近于 0，
        任何非零值或上升趋势即为异常信号。

        基准值(accurate_value)固定为 0，表示"正常时应为零计数"。
        推荐算法基于参数名称中的关键词特征判定。

        例如: "坏数据计数" → recommended_algorithm="zero-threshold"
              "错误次数"   → recommended_algorithm="zero-threshold"

        Args:
            params: 被分类为 COUNTER_ERROR 的参数列表

        Returns:
            错误计数类参数分析结果列表
        """
        results: List[CounterErrorAnalysis] = []

        for param in params:
            para_name = param.para_name or ""
            proc_desc = param.proc_desc or ""

            # 基于 para_name 中的关键词特征判定推荐算法
            recommended_algorithm = cls._determine_counter_error_algorithm(para_name)

            analysis = CounterErrorAnalysis(
                param_id=param.id,
                para_code=param.para_code,
                para_name=param.para_name,
                param_type=ParamTypeEnum.COUNTER_ERROR,
                accurate_value=0,  # 错误计数类正常值应为 0
                recommended_algorithm=recommended_algorithm,
                proc_desc=proc_desc,
            )
            results.append(analysis)
            logger.debug(
                f"错误计数类参数 {param.para_code}: "
                f"基准值=0, 推荐算法={recommended_algorithm}"
            )

        return results

    @classmethod
    def _determine_counter_error_algorithm(cls, para_name: str) -> str:
        """
        基于参数名称判定错误计数类参数的推荐算法

        错误计数类参数正常情况下值应为 0，非零即为异常。
        推荐使用零阈值法（zero-threshold）作为核心检测逻辑：
        当计数 > 0 时即判定为异常，同时结合累计趋势辅助判断。

        Args:
            para_name: 参数名称

        Returns:
            推荐算法标识字符串
        """
        # 错误计数类统一推荐零阈值法，后续可根据关键词细分
        return "zero-threshold"

    @classmethod
    def _serialize_counter_error(cls, results: List[CounterErrorAnalysis]) -> List[dict]:
        """将错误计数类分析结果转为可序列化的字典列表"""
        return [
            {
                "paramId": r.param_id,
                "paraCode": r.para_code,
                "paraName": r.para_name,
                "paramType": r.param_type.value,
                "accurateValue": r.accurate_value,
                "recommendedAlgorithm": r.recommended_algorithm,
                "procDesc": r.proc_desc,
            }
            for r in results
        ]

    @classmethod
    def _analyze_time_params(cls, params: List[BParam]) -> List[TimeParamAnalysis]:
        """
        解析时间类参数，推荐算法

        时间类参数是连续时序数据（GPS时间、时钟周期、时标等），
        异常表现为突变、跳变或停滞，推荐使用时序预测法检测。

        时间类无固定基准值，accurate_value 设为 None。

        例如: "GPS秒值" → recommended_algorithm="time-series-forecast"
              "时钟周期" → recommended_algorithm="time-series-forecast"

        Args:
            params: 被分类为 TIME 的参数列表

        Returns:
            时间类参数分析结果列表
        """
        results: List[TimeParamAnalysis] = []

        for param in params:
            para_name = param.para_name or ""
            proc_desc = param.proc_desc or ""

            # 基于 para_name 判定推荐算法
            recommended_algorithm = cls._determine_time_algorithm(para_name)

            analysis = TimeParamAnalysis(
                param_id=param.id,
                para_code=param.para_code,
                para_name=param.para_name,
                param_type=ParamTypeEnum.TIME,
                accurate_value=None,  # 时间类无固定基准值
                recommended_algorithm=recommended_algorithm,
                proc_desc=proc_desc,
            )
            results.append(analysis)
            logger.debug(
                f"时间类参数 {param.para_code}: "
                f"推荐算法={recommended_algorithm}"
            )

        return results

    @classmethod
    def _determine_time_algorithm(cls, para_name: str) -> str:
        """
        基于参数名称判定时间类参数的推荐算法

        时间类参数是连续时序数据，异常表现为突变/跳变/停滞。
        推荐使用时序预测法（time-series-forecast）：
        通过预测下一个时间点的期望值，与实际值对比检测异常跳变。

        Args:
            para_name: 参数名称

        Returns:
            推荐算法标识字符串
        """
        # 时间类统一推荐时序预测法，后续可根据关键词细分
        return "time-series-forecast"

    @classmethod
    def _serialize_time_param(cls, results: List[TimeParamAnalysis]) -> List[dict]:
        """将时间类分析结果转为可序列化的字典列表"""
        return [
            {
                "paramId": r.param_id,
                "paraCode": r.para_code,
                "paraName": r.para_name,
                "paramType": r.param_type.value,
                "accurateValue": r.accurate_value,
                "recommendedAlgorithm": r.recommended_algorithm,
                "procDesc": r.proc_desc,
            }
            for r in results
        ]

    @classmethod
    def _callback_param_algorithm(cls, algorithm_list: List[dict]) -> None:
        """
        统一回传参数算法推荐结果到 Java 主服务

        健康状态类、错误计数类和时间类使用同一接口，
        通过 recommendedAlgorithm 字段区分不同类型
        （frequency-statistics / zero-threshold / time-series-forecast）。
        回传失败仅记录日志，不影响分类结果的返回。

        Args:
            algorithm_list: 统一的参数算法推荐结果列表
        """
        try:
            HttpClient.post_param_algorithm_batch(algorithm_list)
        except Exception as e:
            logger.error(f"参数算法推荐回传异常: {e}")

    @classmethod
    def _classify_counter_subtype(cls, para_name: str) -> ParamTypeEnum:
        """分类计数器的子类型"""
        if any(kw in para_name for kw in cls.COUNTER_ERROR_KEYWORDS):
            return ParamTypeEnum.COUNTER_ERROR
        return ParamTypeEnum.COUNTER_NORMAL

    @classmethod
    def _matches_keywords(cls, text: str, keywords: List[str]) -> bool:
        """检查文本是否包含关键词列表中的任何一个词"""
        if not text:
            return False
        return any(keyword in text for keyword in keywords)

    @classmethod
    def print_classification_results(cls, params: List[BParam],
                                     classification_results: Dict[int, ParamTypeEnum]) -> None:
        """将分类结果打印到控制台"""
        console = Console()
        console.print("\n" + "=" * 60, style="bold blue")
        console.print("参数分类结果", style="bold blue", justify="center")
        console.print("=" * 60, style="bold blue")

        type_groups: Dict[str, List[BParam]] = {}
        for param in params:
            if param.id in classification_results:
                param_type_enum = classification_results[param.id]
                type_groups.setdefault(param_type_enum.value, []).append(param)

        # 定义一个期望的排序顺序
        type_order = [e.value for e in ParamTypeEnum]
        sorted_groups = sorted(type_groups.items(),
                               key=lambda item: type_order.index(item[0]) if item[0] in type_order else -1)

        for type_name, group_params in sorted_groups:
            if not group_params:
                continue

            group_params.sort(key=lambda p: p.para_code or "")

            table = Table(show_header=True, header_style="bold magenta")
            table.add_column("参数代号", width=12, no_wrap=True)
            table.add_column("参数名称", width=30)
            table.add_column("处理方法", width=12, no_wrap=True)
            table.add_column("处理描述", width=30)

            for param in group_params:
                proc_method = cls._format_proc_desc_simple(param.proc_id)
                table.add_row(
                    param.para_code or "N/A",
                    param.para_name or "N/A",
                    proc_method,
                    param.proc_desc or ""
                )

            console.print(f"\n[bold green]【{type_name}】 ({len(group_params)}个)[/bold green]")
            console.print(table)

        console.print("\n" + "=" * 60, style="bold blue")
        console.print("分类统计", style="bold blue", justify="center")
        total_count = len(params)
        for type_name, group_params in sorted_groups:
            count = len(group_params)
            percentage = (count / total_count * 100) if total_count > 0 else 0
            console.print(f"  {type_name}: {count}个 ({percentage:.1f}%)")
        console.print(f"  [bold]总计: {total_count}个[/bold]")
        console.print("=" * 60, style="bold blue")

    @classmethod
    def _format_proc_desc_simple(cls, proc_id: Optional[int]) -> str:
        """简化格式化处理方法描述"""
        if proc_id is None:
            return "未知"
        proc_name = cls.PROC_ID_MAPPING.get(proc_id, f"未知({proc_id})")
        return f"{proc_id}-{proc_name}"


def classify_and_print_params(params: List[BParam]) -> Dict[int, ParamTypeEnum]:
    """便捷函数：对参数进行分类并打印结果"""
    classification_results = ParamClassifier.classify_params(params)
    ParamClassifier.print_classification_results(params, classification_results)
    return classification_results


def export_classification_to_html(params: List[BParam],
                                  classification_results: Dict[int, ParamTypeEnum],
                                  filename: str = "param_classification.html"):
    """导出参数分类结果为HTML表格"""
    type_groups: Dict[str, List[BParam]] = {}
    for param in params:
        if param.id in classification_results:
            param_type_enum = classification_results[param.id]
            type_groups.setdefault(param_type_enum.value, []).append(param)

    type_order = [e.value for e in ParamTypeEnum]
    sorted_groups = sorted(type_groups.items(),
                           key=lambda item: type_order.index(item[0]) if item[0] in type_order else -1)

    html = [
        '<!DOCTYPE html>', '<html lang="zh-CN">', '<head>', '<meta charset="UTF-8">',
        '<title>参数分类结果</title>', '<style>',
        'body { font-family: "Segoe UI", "Microsoft YaHei", sans-serif; margin: 20px; }',
        'table { border-collapse: collapse; width: 90%; margin: 20px auto; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }',
        'th, td { border: 1px solid #ddd; padding: 10px 14px; text-align: left; word-break: break-all; }',
        'th { background-color: #4CAF50; color: white; }',
        'caption { font-size: 24px; font-weight: bold; margin: 20px 0; color: #333; }',
        'tr:nth-child(even) { background-color: #f2f2f2; }',
        '</style>', '</head>', '<body>'
    ]

    for type_name, group_params in sorted_groups:
        if not group_params:
            continue
        group_params.sort(key=lambda p: p.para_code or "")
        html.append(f'<table>')
        html.append(f'<caption>【{type_name}】 ({len(group_params)}个)</caption>')
        html.append('<tr><th>参数代号</th><th>参数名称</th><th>处理方法</th><th>处理描述</th></tr>')
        for param in group_params:
            proc_method = ParamClassifier._format_proc_desc_simple(param.proc_id)
            html.append(f'<tr>'
                        f'<td>{param.para_code or "N/A"}</td>'
                        f'<td>{param.para_name or "N/A"}</td>'
                        f'<td>{proc_method}</td>'
                        f'<td>{param.proc_desc or ""}</td>'
                        f'</tr>')
        html.append('</table>')

    html.append('</body></html>')
    with open(filename, 'w', encoding='utf-8') as f:
        f.write('\n'.join(html))
    print(f"✅ 已导出参数分类结果到 {filename}，请用浏览器打开查看。")
