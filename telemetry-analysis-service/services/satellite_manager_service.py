"""
卫星运管系统 API 调用服务
使用 httpx 调用卫星运管系统遥测数据查询接口
"""

import logging
import re
from datetime import datetime
from typing import Optional, List

import httpx

from core.config import settings
from core.cache import get_b_param_by_id
from schemas.b_param_data import BParamData
from schemas.satellite_telemetry import ParamDataQueryConditionDTO


logger = logging.getLogger(__name__)


class ParamDataService:
    """卫星运管系统 API 调用服务类"""

    def __init__(self):
        self.base_url = settings.external_api.base_url
        self.system_key = settings.external_api.system_key  # 直接从配置读取密钥
        self.timeout = 300.0  # 请求超时时间（秒），5分钟

    @staticmethod
    def _parse_datetime(datetime_str: Optional[str]) -> Optional[datetime]:
        """安全地将字符串解析为 datetime 对象"""
        if not datetime_str:
            return None
        for fmt in ("%Y-%m-%d %H:%M:%S.%f", "%Y-%m-%d %H:%M:%S"):
            try:
                return datetime.strptime(datetime_str, fmt)
            except ValueError:
                continue
        logger.warning(f"无法解析日期时间字符串: {datetime_str}")
        return None

    @staticmethod
    def _safe_float_cast(value: Optional[str]) -> Optional[float]:
        """
        安全地将包含描述、单位或纯数值的字符串转换为浮点数。
        1. "1-开机" -> 1.0
        2. "1.23摄氏度" -> 1.23
        3. "1.23" -> 1.23
        """
        if value is None:
            return None
        
        # 正则表达式尝试匹配数字部分（可以是整数或浮点数）
        # 它会处理 "1-开机"、"1.23摄氏度"、"-5.5V" 等情况
        match = re.match(r"^\s*(-?\d+(\.\d+)?)\s*", str(value))
        
        if match:
            try:
                return float(match.group(1))
            except (ValueError, TypeError):
                pass
        
        logger.warning(f"无法从字符串 '{value}' 中提取有效的数值。")
        return None

    async def query_param_data_for_table(
        self,
        query_condition: ParamDataQueryConditionDTO
    ) -> List[BParamData]:
        """
        调用卫星运管系统遥测参数查询接口，并返回 BParamData 对象列表

        Args:
            query_condition: 查询条件

        Returns:
            List[BParamData]: 查询结果列表，失败时返回空列表
        """
        url = f"{self.base_url}/sat-telemetry/paramData/queryForTable"

        if not self.system_key:
            logger.error("SYSTEM_KEY 未在 config.yaml 文件中配置")
            return []

        headers = {
            "Content-Type": "application/json",
            "systemKey": self.system_key,
            "Origin": "https://satmanager.qxsjcloud.com",
        }
        payload = query_condition.to_java_dict()

        try:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                response = await client.post(url=url, json=payload, headers=headers)
                response.raise_for_status()
                response_data = response.json()

                results: List[BParamData] = []
                if response_data.get("status") and isinstance(response_data.get("info"), list):
                    for item in response_data["info"]:
                        # 1. 获取顶层的星上时间
                        satellite_time_str = item.get("satelliteTime")

                        # 2. 遍历字典，找到动态的参数ID和其对应的详情字典
                        param_id_str = None
                        details_dict = {}
                        for key, value in item.items():
                            if key != "satelliteTime" and isinstance(value, dict):
                                param_id_str = key
                                details_dict = value
                                break  # 假设每个info项只包含一个参数ID

                        if not param_id_str:
                            logger.warning(f"在响应中未能解析出参数ID: {item}")
                            continue
                        
                        # 3. 基于缓存中心，丰富 BParamData 对象
                        cached_param = get_b_param_by_id(int(param_id_str))

                        # 优先使用 paramValue，如果不存在，则尝试从 paramValueDetail 转换
                        eng_value = self._safe_float_cast(details_dict.get("paramValue"))
                        if eng_value is None:
                            eng_value = self._safe_float_cast(details_dict.get("paramValueDetail"))

                        b_param_data = BParamData(
                            # 从 API 获取
                            param_id=int(param_id_str),
                            raw_value=details_dict.get("rawValue"),
                            param_value=eng_value,
                            param_value_detail=details_dict.get("paramValueDetail"),
                            delay_flag=details_dict.get("delayFlag"),
                            error_flag=details_dict.get("errorFlag"),
                            satellite_time=self._parse_datetime(satellite_time_str),
                            corrected_satellite_time=self._parse_datetime(details_dict.get("correctedSatelliteTime")),
                            insert_time=self._parse_datetime(details_dict.get("insertTime")),
                            task_id=details_dict.get("taskId"),
                            package_id=details_dict.get("packageId"),
                            # 从缓存填充
                            param=cached_param,
                            para_name=cached_param.para_name if cached_param else None,
                            para_code=cached_param.para_code if cached_param else None,
                            satellite_id=cached_param.satellite_id if cached_param else None,
                        )
                        results.append(b_param_data)
                return results

        except httpx.HTTPStatusError as e:
            logger.error(f"卫星运管系统 API 调用失败，状态码: {e.response.status_code}, 响应: {e.response.text}")
            return []
        except Exception as e:
            logger.error(f"卫星运管系统 API 调用异常: {e}", exc_info=True)
            return []

    async def query_param_data_for_echarts(
        self,
        query_condition: ParamDataQueryConditionDTO
    ) -> dict:
        """
        调用卫星运管系统遥测参数查询接口（Echarts格式），返回按参数分组的 BParamData 对象列表

        Args:
            query_condition: 查询条件

        Returns:
            dict: 查询结果字典，格式为 {param_id: {'param': BParam, 'data_list': List[BParamData]}}
                 失败时返回空字典
        """
        url = f"{self.base_url}/sat-telemetry/paramData/queryForEcharts"

        if not self.system_key:
            logger.error("SYSTEM_KEY 未在 config.yaml 文件中配置")
            return {}

        headers = {
            "Content-Type": "application/json",
            "systemKey": self.system_key,
            "Origin": "https://satmanager.qxsjcloud.com",
        }
        payload = query_condition.to_java_dict()

        try:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                response = await client.post(url=url, json=payload, headers=headers)
                response.raise_for_status()
                response_data = response.json()

                results = {}
                if response_data.get("status") and isinstance(response_data.get("info"), dict):
                    for param_id_str, data_list in response_data["info"].items():
                        if isinstance(data_list, list):
                            # 基于缓存中心，获取 BParam 对象
                            cached_param = get_b_param_by_id(int(param_id_str))
                            
                            if cached_param:
                                param_data_list = []
                                for item in data_list:
                                    # 数据格式：[satelliteTime, paramValue, paramValueDetail]
                                    satellite_time_str = item[0]
                                    param_value = item[1]
                                    param_value_detail = item[2]

                                    b_param_data = BParamData(
                                        # 从 API 获取
                                        param_id=int(param_id_str),
                                        param_value=param_value,
                                        param_value_detail=param_value_detail,
                                        satellite_time=self._parse_datetime(satellite_time_str),
                                        # 从缓存填充
                                        param=cached_param,
                                        para_name=cached_param.para_name,
                                        para_code=cached_param.para_code,
                                        satellite_id=cached_param.satellite_id,
                                    )
                                    param_data_list.append(b_param_data)
                                
                                # 使用参数ID作为 key，BParam 对象作为值的一部分
                                results[int(param_id_str)] = {
                                    'param': cached_param,
                                    'data_list': param_data_list
                                }
                            else:
                                logger.warning(f"未找到参数ID {param_id_str} 对应的缓存参数信息")
                
                return results

        except httpx.HTTPStatusError as e:
            logger.error(f"卫星运管系统 API 调用失败，状态码: {e.response.status_code}, 响应: {e.response.text}")
            return {}
        except Exception as e:
            logger.error(f"卫星运管系统 API 调用异常: {e}", exc_info=True)
            return {}
