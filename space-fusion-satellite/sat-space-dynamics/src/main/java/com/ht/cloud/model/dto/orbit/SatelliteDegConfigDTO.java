package com.ht.cloud.model.dto.orbit;

import com.ht.cloud.model.entity.BSatelliteDegConfig;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
@Data
@NoArgsConstructor
public class SatelliteDegConfigDTO {


    private Long id;

    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 基准卫星ID
     */
    private Long refSatelliteId;

    /**
     * 虚拟基准卫星ID
     */
    private Long virtualRefSatelliteId;

    /**
     * 与基准星标称相位差deg
     */
    private double refRelativeDeg;

    /**
     * 相对相位下边界deg
     */
    private double relativeLowerDeg;

    /**
     * 相对相位上边界deg
     */
    private double relativeUpperDeg;

    /**
     * 与基准星标称RAAN差deg
     */
    private double refRelativeRaanDeg;

    /**
     * 相对RAAN下边界deg
     */
    private double relativeRaanLowerDeg;

    /**
     * 相对RAAN上边界deg
     */
    private double relativeRaanUpperDeg;

    public BSatelliteDegConfig transEty() {
        BSatelliteDegConfig satelliteDegConfig = new BSatelliteDegConfig( refRelativeDeg,  relativeLowerDeg,  relativeUpperDeg,  refRelativeRaanDeg,  relativeRaanLowerDeg,  relativeRaanUpperDeg);
        satelliteDegConfig.setSatelliteId(satelliteId);
        satelliteDegConfig.setId(id);
        satelliteDegConfig.setRefSatelliteId(refSatelliteId);
        satelliteDegConfig.setVirtualRefSatelliteId(virtualRefSatelliteId);
        return satelliteDegConfig;
    }
}
