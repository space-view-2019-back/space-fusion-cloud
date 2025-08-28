package com.ht.cloud.model.bo.intg;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.BCurve;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;


@Data
@EqualsAndHashCode(callSuper = false)
public class SyncCurveBo implements Serializable {

    /**
     * 曲线代号
     */
    private String c;

    /**
     * 曲线含义描述
     */
    private String cD;

    /**
     * 具体位置点信息
     */
    private List<SyncCurvePointBo> pL;

    public BCurve tranEny(Long satelliteId) {
        BCurve entity = new BCurve();
        entity.setId(IdUtil.getSnowflakeNextIdStr());
        entity.setCode(getC());
        entity.setCurveDesc(getCD());
        entity.setSatelliteId(satelliteId);
        entity.setPointNum(getPL().size());
        return entity;
    }
}
