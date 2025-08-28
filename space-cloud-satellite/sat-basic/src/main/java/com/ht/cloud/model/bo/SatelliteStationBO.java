package com.ht.cloud.model.bo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class SatelliteStationBO {
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 对应satellite表主键
     */
    private Long satelliteId;

    /**
     * 卫星对应的地面站id
     */
    private Long stationId;
    /**
     * 卫星名
     */
    private String satelliteName;
    /**
     * 地面站名
     */
    private String stationName;
}
