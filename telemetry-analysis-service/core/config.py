"""
本模块为整个应用程序提供一个统一的、只读的配置接口。

它负责：
1.  安全地定位项目根目录。
2.  加载一次 `config.yaml` 文件。
3.  使用 `python-box` 将配置字典转换为可通过属性访问的对象。

其他任何模块需要访问配置时，都应从本模块导入 `settings` 对象。
例如: `from core.config import settings`
"""

import yaml
from box import Box

from utils.path_util import get_project_root


def _load_config() -> Box:
    """
    查找并加载配置文件，然后将其转换为Box对象。
    此函数在模块首次导入时被调用一次。
    """
    try:
        project_root = get_project_root()
        config_path = project_root / "config.yaml"

        if not config_path.exists():
            raise FileNotFoundError(f"配置文件未找到: {config_path}")

        with open(config_path, 'r', encoding='utf-8') as f:
            # 使用 Box 将字典转换为可通过属性访问的对象
            # frozen_box=True 使其变为只读，防止在程序中被意外修改
            return Box(yaml.safe_load(f), frozen_box=True)

    except Exception as e:
        print(f"加载配置文件时发生严重错误: {e}")
        # 在无法加载配置时，最好直接退出程序，因为后续操作很可能都会失败
        raise SystemExit(1) from e


# settings 是一个全局单例，在模块首次被导入时创建。
# 之后所有对 `from core.config import settings` 的调用都将引用这个已加载和解析过的对象。
settings = _load_config()
