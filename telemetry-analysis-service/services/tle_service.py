from sqlmodel import Session
from datetime import datetime, timedelta
from crud import crud_tle
from models.tle import BTle
import logging

class TleService:
    def __init__(self):
        self.logger = logging.getLogger("TleService")

    def calculate_orbital_period_from_tle(self, db: Session, *, satellite_id: int, time_range: list[str]) -> float | None:
        """
        根据TLE数据计算卫星的轨道周期。

        Args:
            db: 数据库会话.
            satellite_id: 卫星ID.
            time_range: 包含开始和结束时间的列表.

        Returns:
            轨道周期（分钟），如果找不到TLE或数据无效则返回None.
        """
        try:
            # 1. 计算时间范围的中点
            start_time = datetime.fromisoformat(time_range[0])
            end_time = datetime.fromisoformat(time_range[1])
            midpoint_time = start_time + (end_time - start_time) / 2
            self.logger.info(f"时间范围中点: {midpoint_time}")

            # 2. 调用CRUD层获取最新的TLE
            self.logger.info(f"正在为卫星 {satellite_id} 查询 {midpoint_time} 之前的最新TLE...")
            tle_record: BTle | None = crud_tle.get_latest_tle_by_time(
                db=db,
                satellite_id=satellite_id,
                target_time=midpoint_time
            )

            if not tle_record:
                self.logger.warning(f"在 {midpoint_time} 之前未找到卫星 {satellite_id} 的TLE记录。")
                return None
            
            self.logger.info(f"成功找到TLE记录，星历时间为: {tle_record.tle_time}")

            # 3. 解析TLE第二行，提取平近点角 (Mean Motion)
            if not tle_record.tle_line2 or len(tle_record.tle_line2) < 63:
                self.logger.error("TLE第二行数据无效或过短。")
                return None

            # TLE格式中，平近点角在第53-63列
            mean_motion_str = tle_record.tle_line2[52:63]
            mean_motion_revs_per_day = float(mean_motion_str)

            if mean_motion_revs_per_day == 0:
                self.logger.error("平近点角为0，无法计算周期。")
                return None

            # 4. 计算轨道周期（分钟）
            # 周期 = 每天的分钟数 / 每天的圈数
            orbital_period_minutes = (24 * 60) / mean_motion_revs_per_day
            
            self.logger.info(f"从TLE计算出轨道周期为: {orbital_period_minutes:.4f} 分钟")
            
            return orbital_period_minutes

        except Exception as e:
            self.logger.error(f"计算轨道周期时发生错误: {e}")
            import traceback
            traceback.print_exc()
            return None 