"""
数据库连接模块
使用 SQLModel 连接 PostgreSQL 数据库
"""
from sqlmodel import Session, create_engine

from core.config import settings

# 从设置中获取数据库连接 URL
DATABASE_URL = settings.database_url

# 创建数据库引擎
# connect_args 用于向数据库驱动程序 (psycopg2) 传递额外参数
# 在这里我们明确指定客户端连接编码为 UTF-8，以避免编码问题
engine = create_engine(
    DATABASE_URL,
    echo=settings.debug,
    connect_args={"client_encoding": "utf8"}
)


def get_session():
    """
    依赖注入函数，为每个请求提供一个数据库会话
    """
    with Session(engine) as session:
        yield session
