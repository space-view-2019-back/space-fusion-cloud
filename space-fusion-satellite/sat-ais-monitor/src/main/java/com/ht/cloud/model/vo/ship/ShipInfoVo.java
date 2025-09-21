package com.ht.cloud.model.vo.ship;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.ShipQueryTypeEnum;
import com.ht.cloud.model.entity.BVoyageData;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Data
@NoArgsConstructor
public class ShipInfoVo {

    private static final long serialVersionUID = 1L;

    private String mmsi;

    private String value;

    private String desc;

    private ShipQueryTypeEnum type;

    private Integer shipType;

    /**
     * 纬度
     */
    private Float lat;

    /**
     * 经度
     */
    private Float lng;

    /**
     * 航迹向
     */
    private Float td;

    public ShipInfoVo(String mmsi, String desc, Integer shipType) {
        this.mmsi = mmsi;
        this.desc = desc;
        this.shipType = shipType;
    }

    public static ShipInfoVo makeVo(BVoyageData data, String item) {
        ShipInfoVo vo = new ShipInfoVo(data.getMmsi(), data.getShipName(), data.getShipType());
        vo.putChangeInfo(data.getMmsi(), ShipQueryTypeEnum.MMSI, item);
        vo.putChangeInfo(data.getImo(), ShipQueryTypeEnum.IMO, item);
        vo.putChangeInfo(data.getShipName(), ShipQueryTypeEnum.NAME, item);
        vo.putChangeInfo(data.getCallSign(), ShipQueryTypeEnum.CALL, item);
        String[] pointInfos = data.getDestination().split(StrUtil.UNDERLINE);
        vo.setLat(Float.valueOf(pointInfos[0]));
        vo.setLng(Float.valueOf(pointInfos[1]));
        vo.setTd(Float.valueOf(pointInfos[2]));
        return vo;
    }

    public void putChangeInfo(String inVal, ShipQueryTypeEnum inType, String item) {
        if (ObjectUtil.isNull(type) && StrUtil.isNotBlank(inVal)
                && inVal.contains(item)) {
            this.value = inVal;
            this.type = inType;
        }
    }

}
