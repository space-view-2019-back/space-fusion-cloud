package com.ht.cloud.model.vo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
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
@Data
@Slf4j
@NoArgsConstructor
public class SateFormationVo {
    /**
     * A-升轨；D-降轨
     */
    private String obitStatus;

    /**
     * AB星间距（km）
     */
    private Double distanceAB;

    /**
     * AC星间距（km）
     */
    private Double distanceAC;

    /**
     * BC星间距（km）
     */
    private Double distanceBC;

    /**
     * BC相位间距（km）
     */
    private Double phaseBC;

    /**
     * 构型状态
     */
    private boolean formation;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime satelliteTime;

    public SateFormationVo(LocalDateTime satelliteTime) {
        this.satelliteTime = satelliteTime;
    }
}
