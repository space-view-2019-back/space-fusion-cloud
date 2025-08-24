"""
本模块定义了基于规则的卫星遥测参数分类体系。

该体系取代了原有的基于LLM的分类方法，通过一系列确定性的、带优先级的规则，
确保参数分类的准确性和一致性。
"""
import re
from enum import Enum
from typing import List, Optional, Tuple

from models.b_param import BParam, ProcIdEnum


class ParameterClassificationRule(Enum):
    """
    遥测参数分类规则枚举。

    每个枚举成员代表一个分类规则，其值是一个元组，包含：
    - category_name (str): 分类的中文名。
    - priority (int): 规则的优先级，数值越高，优先级越高。
    - proc_ids (List[ProcIdEnum]): 允许的 proc_id 枚举成员列表。如果为空，则不限制 proc_id。
    - name_regex_patterns (List[str]): 用于匹配参数名称的正则表达式列表。
    - desc_regex_patterns (List[str]): 用于匹配处理过程描述(proc_desc)的正则表达式列表。如果为空，则不进行此项检查。
    """
    # --- 规则定义 ---
    # 元组结构: (分类中文名, 优先级, [proc_id列表], [参数名正则列表], [描述正则列表])

    # --- 最高优先级：预留/占位 ---
    IGNORED_PLACEHOLDER = (
        "预留占位型", 100, [],
        [r"预留", r"备用", r"保留", r"弃用"],
        []
    )

    ERROR_COUNTER = (
        "错误计数型", 90, [ProcIdEnum.UNSIGNED_INTEGER],
        [r"坏.*数$", r"溢出计数$", r"SEU计数$", r"复位.*数$", r"翻转计数$", r"错.*计数",
         r"异常.*计数$", r"复位计数$", r"无效.*计数$", r"离线计数$", r"超时计数$", r"不变计数$",
         r"不执行计数$",],
        []
    )

    REGULAR_COUNTER = (
        "常规计数型", 85, [ProcIdEnum.UNSIGNED_INTEGER],
        [r"计数", r"计次", r"累计", r"总数", r"次数"],
        []
    )

    HEALTH_STATUS = (
        "健康状态型", 80, [ProcIdEnum.STATUS_CODE],
        [],
        [r"(正常|异常|健康|不健康|无效|不变|不更新|不足|错误|正确|有效|不成功|成功|不引入|引入|无应答|有应答){2}"]
    )

    REGULAR_STATUS = (
        "常规状态型", 70, [ProcIdEnum.STATUS_CODE],
        [],
        []
    )

    # --- 核心业务与物理量 ---
    ATTITUDE_ORBIT = (
        "姿态轨道型", 60, [],
        [r"四元数", r"角速度", r"欧拉角", r"星历", r"位置矢量", r"速度矢量", r"姿态角", r"姿态角速度"],
        []
    )

    # --- 系统与配置 ---
    STATIC_CONFIG = (
        "静态配置型", 50, [ProcIdEnum.UNSIGNED_INTEGER, ProcIdEnum.STATUS_CODE],
        [r"版本号", r"ID", r"地址", r"指针", r"序列号", r"标识", r"卫星号"],
        []
    )

    CONTINUOUS_NUMERIC = (
        "连续数值型", 40,
        [
            ProcIdEnum.UNSIGNED_INTEGER,
            ProcIdEnum.SIGNED_INTEGER,
            ProcIdEnum.UNSIGNED_CURVE_MAPPING,
            ProcIdEnum.SIGNED_CURVE_MAPPING,
            ProcIdEnum.TEMPERATURE_FORMULA,
            ProcIdEnum.SINGLE_PRECISION_FLOAT,
            ProcIdEnum.DOUBLE_PRECISION_FLOAT
        ],
        [],
        []
    )
    # 加入组合参数的判断

    def __init__(self, category_name: str, priority: int, proc_ids: List[ProcIdEnum], name_regex_patterns: List[str], desc_regex_patterns: List[str]):
        self.category_name = category_name
        self.priority = priority
        self.proc_ids = proc_ids
        self.name_regex_patterns = name_regex_patterns
        self.desc_regex_patterns = desc_regex_patterns

    @classmethod
    def get_sorted_rules(cls) -> List['ParameterClassificationRule']:
        """按优先级从高到低获取所有规则"""
        return sorted(list(cls), key=lambda rule: rule.priority, reverse=True)


class RuleBasedParameterClassifier:
    """
    基于规则的遥测参数分类器。
    """

    def __init__(self, rules: List[ParameterClassificationRule]):
        self.rules = rules

    def classify(self, param: BParam) -> Optional[str]:
        """
        根据提供的规则对单个参数进行分类。
        优先级高的规则会先进行匹配。

        Args:
            param (BParam): BParam 模型实例，至少包含 para_name 和 proc_id。

        Returns:
            Optional[str]: 匹配到的分类中文名，如果无匹配则返回 None。
        """
        if not param or not param.para_name:
            return None

        # 清理首尾空格，增强健壮性
        para_name_cleaned = param.para_name.strip()
        proc_desc_cleaned = param.proc_desc.strip() if param.proc_desc else ""

        for rule in self.rules:
            # 检查每个条件，如果条件列表不为空但检查不通过，则跳过此规则
            if rule.proc_ids and param.proc_id not in [p.value for p in rule.proc_ids]:
                continue

            if rule.name_regex_patterns and not any(re.search(pattern, para_name_cleaned, re.IGNORECASE) for pattern in rule.name_regex_patterns):
                continue

            if rule.desc_regex_patterns:
                if not proc_desc_cleaned or not any(re.search(pattern, proc_desc_cleaned, re.IGNORECASE) for pattern in rule.desc_regex_patterns):
                    continue

            # 如果所有非空检查都通过了，则匹配成功
            return rule.category_name

        return None


# 创建一个分类器实例以供全局使用
param_classifier = RuleBasedParameterClassifier(ParameterClassificationRule.get_sorted_rules())

__all__ = ["ParameterClassificationRule", "RuleBasedParameterClassifier", "param_classifier"]
