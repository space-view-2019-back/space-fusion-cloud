package com.ht.cloud.model.bo.intg;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.BCurvePoint;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class SyncCurvePointBo {

    /**
     * X轴坐标
     */
    private Double x;

    /**
     * Y轴坐标
     */
    private Double y;

    public BCurvePoint tranEny(Long satelliteId, String curveId) {
        BCurvePoint entity = new BCurvePoint();
        entity.setId(IdUtil.getSnowflakeNextIdStr());
        entity.setCurveId(curveId);
        entity.setPointX(getX());
        entity.setPointY(getY());
        entity.setSatelliteId(satelliteId);
        return entity;
    }

}
