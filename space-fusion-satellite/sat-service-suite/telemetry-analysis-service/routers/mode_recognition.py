"""
BIC+HMM 卫星遥测参数模态识别 API

提供对遥测时间序列参数自动识别工作模态的接口。
"""

from collections import defaultdict
from typing import Dict, List

from fastapi import APIRouter, Body

from schemas.b_param_data import BParamData
from schemas.joint_mode_recognition import (
    JointModeRecognitionRequest,
    JointModeRecognitionResult,
)
from schemas.mode_recognition import ModeRecognitionResult
from utils.bic_hmm_recognizer import BicHmmRecognizer
from utils.joint_bic_hmm_recognizer import JointBicHmmRecognizer

router = APIRouter(
    prefix="/mode",
    tags=["模态识别"],
)

# 初始化识别器 (内部无状态, 可全局共用)
recognizer = BicHmmRecognizer()
joint_recognizer = JointBicHmmRecognizer(single_recognizer=recognizer)


@router.post(
    "/recognize",
    response_model=Dict[int, ModeRecognitionResult],
    summary="对遥测参数执行模态识别",
    description="接收遥测参数数据列表, 基于 BIC+HMM 模型为每个参数自动确定最优工作模态数, "
                "并解码出每个数据点所属的模态编号。",
)
def run_modal_recognition(
        data_list: List[BParamData] = Body(..., description="待分析的遥测参数数据列表"),
) -> Dict[int, ModeRecognitionResult]:
    """
    对遥测参数数据进行分组与 BIC+HMM 模态识别。

    - **data_list**: 包含 BParamData 对象的列表, 可能混合了多个参数的数据。

    返回一个字典, 其中:
    - key 是参数的 ID (`param_id`)。
    - value 是一个 ModeRecognitionResult 对象, 包含最优模态数、各模态统计、
      完整状态序列以及 BIC 评分明细。
    """
    # 1. 按 param_id 分组
    grouped_data: Dict[int, List[BParamData]] = defaultdict(list)
    for data_point in data_list:
        if data_point.param_id is not None:
            grouped_data[data_point.param_id].append(data_point)

    analysis_results: Dict[int, ModeRecognitionResult] = {}

    # 2. 对每个参数独立执行模态识别
    for param_id, param_data_list in grouped_data.items():
        try:
            result = recognizer.recognize(param_data_list)
            if result is not None:
                analysis_results[param_id] = result
        except Exception as exc:
            # 单个参数失败不影响其他参数
            from utils.bic_hmm_recognizer import logger  # 局部导入避免循环
            logger.error(
                "参数 %d 模态识别异常: %s", param_id, exc, exc_info=True,
            )
            continue

    return analysis_results


@router.post(
    "/recognize-joint",
    response_model=Dict[str, JointModeRecognitionResult],
    summary="对主参数与参考参数自动识别并执行联合模态识别",
    description="接收遥测参数数据列表、主参数 ID 与参考参数 ID, 服务端会自动: "
                "(1) 对每个候选参数训练单变量 HMM 解码状态序列; "
                "(2) 对每个 (主参数, 参考参数) 对计算状态序列的归一化互信息 (NMI); "
                "(3) 仅对 NMI 超过阈值的参数对, 执行多变量 BIC+HMM (对角协方差) "
                "联合识别; "
                "(4) 返回结果包含每个主参数的正常状态, 以及各参考参数在"
                "该状态下的数值正常范围 (mean ± 2·std)。",
)
def run_joint_modal_recognition(
        request: JointModeRecognitionRequest = Body(
            ..., description="联合模态识别请求体",
        ),
) -> Dict[str, JointModeRecognitionResult]:
    """
    对 (主参数, 参考参数) 对执行成对自动检测 + 联合 BIC+HMM 模态识别。

    - **request.param_data**: 原始遥测数据, 与 /recognize 入参一致
    - **request.primary_param_ids**: 主参数 ID 列表 (大致范围)
    - **request.reference_param_ids**: 参考参数 ID 列表 (大致范围)

    返回:
        Dict[str, JointModeRecognitionResult], 键为 "min_id-max_id"。
        仅包含 NMI 通过阈值且联合识别成功的参数对。
        每个结果包含主参数正常状态 (total_count 最大的联合模态),
        以及该状态下主参数与参考参数的数值正常范围 (mean ± 2·std)。
    """
    try:
        return joint_recognizer.recognize(request)
    except Exception as exc:
        # 整体异常时记录日志并返回空字典, 不抛 5xx
        from utils.bic_hmm_recognizer import logger
        logger.error("联合模态识别整体异常: %s", exc, exc_info=True)
        return {}