package com.ht.cloud.model.bo;


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class GnssData extends BaseData {

    private String cameraR_pushT;
    private String cameraL_pushT;
    private String UTC_total_second;
    private String UTC_total_ms;
    private BigDecimal satelliteX;
    private BigDecimal satelliteY;
    private BigDecimal satelliteZ;
    private BigDecimal satelliteVelX;
    private BigDecimal satelliteVelY;
    private BigDecimal satelliteVelZ;
    private String semimajor_axis;
    private String eccentricity;
    private String inclination;
    private String ascending_node;
    private String argument_perigee;
    private String mean_anomaly;
    private String position_type;
    private String imageR_longitude;
    private String imageR_latitude;
    private String imageL_longitude;
    private String imageL_latitude;
    @Transient
    private String checkKey;

    @Override
    public BigDecimal getImageTime() {
        return BigDecimal.valueOf(Long.valueOf(UTC_total_second) + Long.valueOf(UTC_total_ms) * 0.001).setScale(0, BigDecimal.ROUND_HALF_UP);
    }
}
