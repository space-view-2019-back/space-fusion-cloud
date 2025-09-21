"""
应用配置模块
管理环境变量、密钥、数据库连接等所有配置项
"""

from pydantic_settings import BaseSettings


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
        env_file = ".env"
        env_file_encoding = "utf-8"


# 全局配置实例
settings = Settings()
