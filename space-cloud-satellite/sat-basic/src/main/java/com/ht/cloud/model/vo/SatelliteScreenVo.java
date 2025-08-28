package com.ht.cloud.model.vo;

import com.ht.cloud.model.entity.BSatellite;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SatelliteScreenVo {

    /**
     * 卫星名称
     */
    private String cnName;

    /**
     * 图片
     */
    private String avatar;


    public static SatelliteScreenVo tranEty(BSatellite satellite) {
        return new SatelliteScreenVo(satellite.getCnName(), satellite.getAvatar());
    }


}
