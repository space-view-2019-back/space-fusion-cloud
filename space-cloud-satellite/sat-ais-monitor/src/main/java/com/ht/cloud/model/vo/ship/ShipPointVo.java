package com.ht.cloud.model.vo.ship;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
public class ShipPointVo {

    private static final long serialVersionUID = 1L;

    /**
     * 船标识
     */
    private String mmsi;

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

    /**
     * 船只类型
     */
    private String st;

    /**
     * 船名
     */
    private String sn;

    @JsonIgnore
    private String ship;

    public void splitInfo() {
        if (StrUtil.isNotBlank(ship)) {
            String[] infos = ship.split(StrUtil.AT);
            sn = infos[0];
            st = infos[1];
        }
    }

}
