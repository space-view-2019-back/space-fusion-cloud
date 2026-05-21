package com.ht.cloud.model.dto.orbit;

import com.ht.cloud.model.entity.BSatelliteDegConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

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

    @Schema(description = "启用标志", example = "true/false")
    /**
     * 启用标志
     */
    @NotNull
    private Boolean enableFlag;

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

    @Schema(description = "轨道高度阈值km")
    /**
     * 轨道高度阈值km
     */
    private Double orbitHeightThreshold;

    @Schema(description = "降交点地方时上边界")
    /**
     * 降交点地方时上边界
     */
    private LocalTime localTimeDnUpper;

    @Schema(description = "降交点地方时下边界")
    /**
     * 降交点地方时下边界
     */
    private LocalTime localTimeDnDown;

    @Schema(description = "轨道平均高度上边界")
    /**
     * 轨道平均高度上边界
     */
    private Double orbitAvgHeightUpper;

    @Schema(description = "轨道平均高度下边界")
    /**
     * 轨道平均高度下边界
     */
    private Double orbitAvgHeightLower;

    @Schema(description = "轨道近地点高度上边界")
    /**
     * 轨道近地点高度上边界
     */
    private Double orbitApogeeHeightUpper;

    @Schema(description = "轨道近地点高度下边界")
    /**
     * 轨道近地点高度下边界
     */
    private Double orbitApogeeHeightLower;

    @Schema(description = "轨道偏心率上边界")
    /**
     * 轨道偏心率上边界
     */
    private Double orbitEccentricityUpper;

    @Schema(description = "轨道偏心率下边界")
    /**
     * 轨道偏心率下边界
     */
    private Double orbitEccentricityLower;

    @Schema(description = "轨道近地点幅角上边界")
    /**
     * 轨道近地点幅角上边界
     */
    private Double orbitArgLatitudeAngleUpper;

    @Schema(description = "轨道近地点幅角下边界")
    /**
     * 轨道近地点幅角下边界
     */
    private Double orbitArgLatitudeAngleLower;

    @Schema(description = "轨道倾角上边界")
    /**
     * 轨道倾角上边界
     */
    private Double orbitInclinationAngleUpper;

    @Schema(description = "轨道倾角下边界")
    /**
     * 轨道倾角下边界
     */
    private Double orbitInclinationAngleLower;

    public BSatelliteDegConfig transEty() {
        BSatelliteDegConfig satelliteDegConfig = new BSatelliteDegConfig( refRelativeDeg,  relativeLowerDeg,  relativeUpperDeg,  refRelativeRaanDeg,  relativeRaanLowerDeg,  relativeRaanUpperDeg);
        satelliteDegConfig.setSatelliteId(satelliteId);
        satelliteDegConfig.setId(id);
        satelliteDegConfig.setRefSatelliteId(refSatelliteId);
        satelliteDegConfig.setVirtualRefSatelliteId(virtualRefSatelliteId);
        satelliteDegConfig.setEnableFlag(enableFlag);
        satelliteDegConfig.setOrbitHeightThreshold(orbitHeightThreshold);
        satelliteDegConfig.setLocalTimeDnDown(localTimeDnDown);
        satelliteDegConfig.setLocalTimeDnUpper(localTimeDnUpper);
        satelliteDegConfig.setOrbitAvgHeightUpper(orbitAvgHeightUpper);
        satelliteDegConfig.setOrbitAvgHeightLower(orbitAvgHeightLower);
        satelliteDegConfig.setOrbitApogeeHeightUpper(orbitApogeeHeightUpper);
        satelliteDegConfig.setOrbitApogeeHeightLower(orbitApogeeHeightLower);
        satelliteDegConfig.setOrbitEccentricityUpper(orbitEccentricityUpper);
        satelliteDegConfig.setOrbitEccentricityLower(orbitEccentricityLower);
        satelliteDegConfig.setOrbitArgLatitudeAngleUpper(orbitArgLatitudeAngleUpper);
        satelliteDegConfig.setOrbitArgLatitudeAngleLower(orbitArgLatitudeAngleLower);
        satelliteDegConfig.setOrbitInclinationAngleUpper(orbitInclinationAngleUpper);
        satelliteDegConfig.setOrbitInclinationAngleLower(orbitInclinationAngleLower);
        return satelliteDegConfig;
    }
}
