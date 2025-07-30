"""
应用配置模块
管理环境变量、密钥、数据库连接等所有配置项
"""

from pathlib import Path
from pydantic_settings import BaseSettings

# 项目根目录，即本文件所在目录(core)的父目录
# Path(__file__) -> D:\...\telemetry-analysis-service\core\config.py
# .parent -> D:\...\telemetry-analysis-service\core
# .parent -> D:\...\telemetry-analysis-service
PROJECT_ROOT = Path(__file__).parent.parent

class Settings(BaseSettings):
    """应用设置类"""

    # 数据库配置
    database_url: str

    # 应用配置
    app_name: str
    app_version: str
    debug: bool

    # 外部 API 配置
    external_api_base_url: str
    system_key: str  # 系统密钥，用于访问外部 API

    class Config:
        # 使用 pathlib 构建 .env 文件的绝对路径
        env_file = PROJECT_ROOT / ".env"
        env_file_encoding = "utf-8"


# 全局配置实例
settings = Settings()
