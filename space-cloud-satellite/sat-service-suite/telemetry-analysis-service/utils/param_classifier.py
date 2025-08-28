"""
参数分类器
根据参数的解析方式(proc_id)和名称进行分类
"""

import logging
from typing import List, Dict, Optional
from enum import Enum

from rich.console import Console
from rich.table import Table

from models.b_param import BParam, ProcIdEnum

logger = logging.getLogger(__name__)


class ParamTypeEnum(str, Enum):
    """参数类型枚举"""
    NUMERIC = "数值类"
    STATUS_BINARY = "状态类（二元状态）"
    STATUS_MULTI = "状态类（多元状态）"
    STATUS_HEALTH = "状态类（健康状态）"
    STATUS_NO_DESC = "状态类（无描述状态）"
    MEMORY = "内存类"
    TIME = "时间类"
    COUNTER_NORMAL = "计数类（常规计数）"
    COUNTER_ERROR = "计数类（错误计数）"
    SYSTEM = "系统类"
    USELESS = "无用类"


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
        "时间", "秒值", "毫秒值", "计时", "定时", "时钟", "周期",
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
        对参数列表进行分类，返回分类结果字典
        
        Args:
            params: 待分类的参数列表
            
        Returns:
            参数ID到分类结果的映射
        """
        logger.info(f"开始对 {len(params)} 个参数进行分类...")
        classification_results = {}
        for param in params:
            try:
                if param.id is not None:
                    classification_results[param.id] = cls._classify_single_param(param)
            except Exception as e:
                logger.error(f"分类参数 {param.para_code} 时发生错误: {e}")
                if param.id is not None:
                    classification_results[param.id] = ParamTypeEnum.NUMERIC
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
