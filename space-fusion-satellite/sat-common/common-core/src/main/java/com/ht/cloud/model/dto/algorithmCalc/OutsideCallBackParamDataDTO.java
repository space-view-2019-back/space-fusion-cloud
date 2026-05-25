package com.ht.cloud.model.dto.algorithmCalc;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OutsideCallBackParamDataDTO {
    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 当前遥测实际开始时间
     * 目前只有星上异常定位用到
     */
    private LocalDateTime telemetryActualStartTime;

    /**
     * 当前遥测实际结束时间
     * 目前只有星上异常定位用到
     */
    private LocalDateTime telemetryActualEndTime;

}
