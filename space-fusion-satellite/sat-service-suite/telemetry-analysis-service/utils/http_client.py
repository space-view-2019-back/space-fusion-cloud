"""
HTTP 请求工具类
基于 httpx 实现统一的 JSON POST 请求，自动携带域名和 Token
"""

import logging
from typing import Any, List

import httpx

from core.config import settings

logger = logging.getLogger(__name__)


class HttpClient:
    """
    HTTP 客户端工具类

    封装通用的域名请求地址和 Token 信息，
    提供统一的 POST JSON 请求方法，自动在 header 中注入 Token。
    """

    BASE_URL: str = settings.external_api_base_url
    TOKEN: str = settings.system_key

    @classmethod
    def _build_headers(cls) -> dict[str, str]:
        """构建请求头，携带 Token"""
        return {
            "Content-Type": "application/json",
            "Authorization": cls.TOKEN,
        }

    @classmethod
    def post_json(cls, url: str, request_body: dict[str, Any]) -> dict[str, Any] | None:
        """
        发送 POST JSON 请求

        Args:
            url: 请求路径（相对路径或完整 URL）。
                 若以 http/https 开头则视为完整 URL，直接使用；
                 否则拼接到 BASE_URL 上。
            request_body: 任意 JSON 请求体对象。

        Returns:
            响应 JSON 解析后的字典；请求失败时返回 None。

        Raises:
            httpx.HTTPStatusError: 当响应状态码非 2xx 时（可通过 raise_for_status 控制）。
        """
        # 拼接完整 URL
        full_url = url if url.startswith(("http://", "https://")) else f"{cls.BASE_URL}{url}"

        headers = cls._build_headers()

        logger.info(f"POST 请求: {full_url}")

        with httpx.Client(timeout=30.0) as client:
            try:
                response = client.post(full_url, json=request_body, headers=headers)
                response.raise_for_status()
                result = response.json()
                logger.info(f"POST 响应成功: status={response.status_code}")
                return result
            except httpx.HTTPStatusError as e:
                logger.error(
                    f"HTTP 状态错误: status={e.response.status_code}, "
                    f"url={full_url}, detail={e.response.text}"
                )
                return None
            except httpx.RequestError as e:
                logger.error(f"请求异常: url={full_url}, error={e}")
                return None
            except Exception as e:
                logger.error(f"未知异常: url={full_url}, error={e}")
                return None

    # ─── 参数算法推荐回传 ────────────────────────────────────────

    # 回传 API 路径（默认值，后续可通过 .env 配置覆盖）
    # 健康状态类和错误计数类使用同一接口，recommendedAlgorithm 区分类型
    PARAM_ALGORITHM_CALLBACK_PATH: str = "/api/param/algorithm-recommend/callback"

    @classmethod
    def post_param_algorithm_batch(cls, param_results: List[dict[str, Any]]) -> dict[str, Any] | None:
        """
        批量回传参数算法推荐结果

        将健康状态类和错误计数类参数的分析结果统一通过同一接口回传，
        通过 recommendedAlgorithm 字段区分不同类型的算法推荐。

        Args:
            param_results: 参数算法推荐结果列表，
                每条记录包含 paramId, paraCode, paramType,
                accurateValue, recommendedAlgorithm, procDesc 等字段。

        Returns:
            响应 JSON 解析后的字典；请求失败时返回 None。
        """
        request_body: dict[str, Any] = {
            "paramAlgorithmResults": param_results,
        }

        logger.info(f"批量回传参数算法推荐: 共 {len(param_results)} 条")

        result = cls.post_json(cls.PARAM_ALGORITHM_CALLBACK_PATH, request_body)

        if result is not None:
            logger.info("参数算法推荐回传成功")
        else:
            logger.warning("参数算法推荐回传失败，不影响分类结果返回")

        return result