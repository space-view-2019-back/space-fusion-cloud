"""
参数分类服务
"""
from typing import List, Dict

from models.b_param import BParam
from schemas.telemetry_parameter_type import param_classifier


class ParamClassifierService:
    """
    提供基于规则的参数分类服务。
    """

    def classify_params(self, params: List[BParam]) -> Dict[int, str]:
        """
        对参数列表进行分类。

        Args:
            params: 待分类的 BParam 对象列表。

        Returns:
            一个字典，其中键是参数的 ID，值是分类名称字符串。
        """
        if not params:
            return {}

        classification_results = {}
        for param in params:
            # 调用全局的规则分类器实例进行分类
            category = param_classifier.classify(param)
            # 使用参数的 para_code 作为键
            if param.para_code is not None:
                classification_results[param.para_code] = category if category else "未分类"

        return classification_results


param_classifier_service = ParamClassifierService()

