package com.ht.cloud.model.vo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 轨道六根数类，用于存储KeplerianOrbit中的轨道参数。
 * @author: JiachengLai
 * @create: 2024-07-24
 **/
@Schema(description = "卫星编队信息")
@Data
@Slf4j
@NoArgsConstructor
public class SateFormationVo {
    @Schema(description = "轨道状态", example = "A", allowableValues = {"A", "D"})
    /**
     * A-升轨；D-降轨
     */
    private String obitStatus;

    @Schema(description = "AB星间距（km）")
    /**
     * AB星间距（km）
     */
    private Double distanceAB;

    @Schema(description = "AC星间距（km）")
    /**
     * AC星间距（km）
     */
    private Double distanceAC;

    @Schema(description = "BC星间距（km）")
    /**
     * BC星间距（km）
     */
    private Double distanceBC;

    @Schema(description = "BC相位间距（km）")
    /**
     * BC相位间距（km）
     */
    private Double phaseBC;

    @Schema(description = "构型状态")
    /**
     * 构型状态
     */
    private boolean formation;

    @Schema(description = "卫星时间", example = "2024-01-01 12:00:00")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime satelliteTime;

    public SateFormationVo(LocalDateTime satelliteTime) {
        this.satelliteTime = satelliteTime;
    }
}
