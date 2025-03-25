package com.sf.core.model.feign.sat.basic;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SatBasicSatellitesDTO {

    /**
     * 卫星ID列表
     */

    @NotNull
    private List<Long> satelliteId;

    private SatBasicSatellitesDTO(List<Long> satelliteId) {
        this.satelliteId = satelliteId;
    }


    public static SatBasicSatellitesDTO of(List<Long> satelliteId) {
        return new SatBasicSatellitesDTO(satelliteId);
    }

    public static SatBasicSatellitesDTO ofEmpty() {
        return new SatBasicSatellitesDTO();
    }

}
