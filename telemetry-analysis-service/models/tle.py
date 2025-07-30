from sqlmodel import Field, SQLModel
from typing import Optional
from datetime import datetime


class BTle(SQLModel, table=True):
    __tablename__ = 'b_tle'

    id: Optional[int] = Field(default=None, primary_key=True)
    name: Optional[str] = Field(default=None)
    tle_line1: Optional[str] = Field(default=None)
    tle_line2: Optional[str] = Field(default=None)
    insert_time: Optional[datetime] = Field(default=None)
    tle_time: Optional[datetime] = Field(default=None)
    satellite_id: Optional[int] = Field(default=None, index=True) 