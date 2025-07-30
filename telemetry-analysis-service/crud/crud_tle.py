from sqlmodel import Session, select
from models.tle import BTle
from datetime import datetime
from sqlalchemy.orm import Query


def get_latest_tle_by_time(db: Session, *, satellite_id: int, target_time: datetime) -> BTle | None:
    """
    根据卫星ID和目标时间，从数据库中获取最接近且不晚于该时间的TLE记录。

    Args:
        db: 数据库会话
        satellite_id: 卫星ID
        target_time: 目标时间点

    Returns:
        BTle模型对象或None
    """
    statement: Query = (
        select(BTle)
        .where(BTle.satellite_id == satellite_id)
        .where(BTle.tle_time <= target_time)
        .order_by(BTle.tle_time.desc())
        .limit(1)
    )
    result = db.exec(statement).first()
    return result 