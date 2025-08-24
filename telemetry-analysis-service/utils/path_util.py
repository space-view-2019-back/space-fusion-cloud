"""
本模块提供项目路径相关的核心工具函数。
"""
from pathlib import Path


def get_project_root() -> Path:
    """
    通过向上查找 pyproject.toml 文件来动态确定项目的根目录。

    这种方法比依赖 __file__ 的相对位置更健壮，无论此函数在哪个模块被调用，
    都能稳定地找到项目的根目录。

    Returns:
        Path: 项目根目录的Path对象。

    Raises:
        FileNotFoundError: 如果无法找到项目根目录。
    """
    # 从当前工作目录开始向上查找，这比依赖__file__更通用
    current_path = Path.cwd()
    while True:
        if (current_path / "pyproject.toml").exists():
            return current_path
        # 如果到达了文件系统的根目录，则停止
        if current_path == current_path.parent:
            break
        current_path = current_path.parent
            
    # 如果在父目录中找不到，尝试基于 __file__ 的路径再次查找，增加健壮性
    file_based_path = Path(__file__).resolve()
    while True:
        if (file_based_path / "pyproject.toml").exists():
            return file_based_path
        if file_based_path == file_based_path.parent:
            raise FileNotFoundError("无法定位项目根目录。请确保项目中存在 'pyproject.toml' 文件。")
        file_based_path = file_based_path.parent


def get_project_path(relative_path: str | Path) -> Path:
    """
    根据相对于项目根目录的路径，构建一个完整的、绝对的Path对象。

    Args:
        relative_path (str | Path): 相对于项目根目录的文件或目录路径。

    Returns:
        Path: 解析后的绝对路径的Path对象。
    """
    return get_project_root() / relative_path
