"""
缓存中心
在应用启动时加载并缓存 b_param 数据
"""
import logging
from typing import List, Dict, Optional

from cachetools import Cache
from sqlmodel import Session

from core.database import engine
from models.b_param import BParam

logger = logging.getLogger(__name__)

# 定义缓存
# 使用简单的内存缓存，因为数据在应用生命周期内是静态的
b_param_by_id_cache: Cache = Cache(maxsize=10 ** 9)
b_param_by_satellite_id_cache: Dict[int, List[BParam]] = {}


def initialize_caches():
    """
    在应用启动时，从数据库加载所有 b_param 数据到缓存中。
    """
    from services.b_param_service import BParamService  # 延迟导入以避免循环依赖

    logger.info("正在初始化参数缓存...")
    try:
        # 直接创建数据库会话，用于非请求上下文的操作
        with Session(engine) as session:
            param_service = BParamService(session)
            all_params = param_service.get_all_params()

            # 清理旧缓存
            b_param_by_id_cache.clear()
            b_param_by_satellite_id_cache.clear()

            # 填充缓存
            for param in all_params:
                if param.id:
                    b_param_by_id_cache[param.id] = param

                if param.satellite_id:
                    if param.satellite_id not in b_param_by_satellite_id_cache:
                        b_param_by_satellite_id_cache[param.satellite_id] = []
                    b_param_by_satellite_id_cache[param.satellite_id].append(param)

        logger.info(f"参数缓存初始化完成。共加载 {len(all_params)} 条参数。")

    except Exception as e:
        logger.error(f"参数缓存初始化失败: {e}", exc_info=True)


def get_b_param_by_id(param_id: int) -> Optional[BParam]:
    """从缓存中通过参数ID获取BParam对象"""
    return b_param_by_id_cache.get(param_id)


def get_b_params_by_satellite_id(satellite_id: int) -> List[BParam]:
    """从缓存中通过卫星ID获取BParam对象列表"""
    return b_param_by_satellite_id_cache.get(satellite_id, [])
