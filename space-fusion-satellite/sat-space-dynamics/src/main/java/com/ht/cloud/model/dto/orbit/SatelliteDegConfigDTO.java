package com.ht.cloud.model.dto.orbit;

import com.ht.cloud.model.entity.BSatelliteDegConfig;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "卫星升交点赤经配置请求参数")
@Data
@NoArgsConstructor
public class SatelliteDegConfigDTO {


    @Schema(description = "配置ID")
    private Long id;

    @Schema(description = "卫星ID", required = true, example = "1")
    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    @Schema(description = "基准卫星ID", example = "2")
    /**
     * 基准卫星ID
     */
    private Long refSatelliteId;

    @Schema(description = "虚拟基准卫星ID", example = "3")
    /**
     * 虚拟基准卫星ID
     */
    private Long virtualRefSatelliteId;

    @Schema(description = "与基准星标称相位差（度）", example = "0.0")
    /**
     * 与基准星标称相位差deg
     */
    private double refRelativeDeg;

    @Schema(description = "相对相位下边界（度）", example = "-5.0")
    /**
     * 相对相位下边界deg
     */
    private double relativeLowerDeg;

    @Schema(description = "相对相位上边界（度）", example = "5.0")
    /**
     * 相对相位上边界deg
     */
    private double relativeUpperDeg;

    @Schema(description = "与基准星标称RAAN差（度）", example = "0.0")
    /**
     * 与基准星标称RAAN差deg
     */
    private double refRelativeRaanDeg;

    @Schema(description = "相对RAAN下边界（度）", example = "-2.0")
    /**
     * 相对RAAN下边界deg
     */
    private double relativeRaanLowerDeg;

    @Schema(description = "相对RAAN上边界（度）", example = "2.0")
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
