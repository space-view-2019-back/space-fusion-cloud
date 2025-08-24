"""
参数分类 API
提供对遥测参数进行规则化分类的接口
"""
from typing import List, Dict

from fastapi import APIRouter, Body, Depends

from models.b_param import BParam
from services.param_classifier_service import ParamClassifierService

# 创建一个专门用于参数分类的路由器
router = APIRouter(
    prefix="/params",
    tags=["参数分类"],
)


@router.post(
    "/classify",
    response_model=Dict[str, str],
    summary="对参数列表进行规则化分类",
    description="接收一个参数对象列表，返回每个参数代码及其对应的分类名称。",
)
def classify_parameters(
        params: List[BParam] = Body(..., description="待分类的参数列表"),
        classifier_service: ParamClassifierService = Depends()
) -> Dict[str, str]:
    """
    接收一个参数对象列表，并使用 ParamClassifierService 对其进行分类。

    - **params**: 包含 BParam 对象的列表。

    返回一个字典，其中键是参数的 para_code，值是分类名称字符串。
    """
    # 调用核心业务逻辑进行参数分类
    classification_results = classifier_service.classify_params(params)
    return classification_results
