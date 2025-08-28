"""
参数服务层
实现参数相关的业务流程
"""
from typing import List
from sqlmodel import Session, select
from models.b_param import BParam


class BParamService:
    """参数业务服务类"""

    def __init__(self, session: Session):
        self.session = session

    def get_all_params(self) -> List[BParam]:
        """从数据库获取所有参数（全量）"""
        statement = select(BParam)
        result = self.session.exec(statement)
        return list(result.all())

    def get_params_by_satellite(self, satellite_id: int) -> List[BParam]:
        """根据卫星ID从数据库获取参数列表（全量）"""
        statement = select(BParam).where(BParam.satellite_id == satellite_id)
        result = self.session.exec(statement)
        return list(result.all())
