package com.ht.cloud.model.dto.hy;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class HyPlanAppNotifyDTO {

    @JsonIgnore
    private Long satelliteId;

    @JsonIgnore
    private Long stationId;

    /**
     * 资源申请ID
     */
    private Long id;
    /**
     * 卫星代号
     */
    private String satelliteCode;
    /**
     * 地面站名称
     */
    private String stationName;
    /**
     * 地面站标识 追加0x
     */
    private String stationCode;

    /**
     * 任务类型
     * 1-测控圈次
     * 2-数传圈次
     */
    private Integer type;
    /**
     * 任务开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;
    /**
     * 任务结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    public HyPlanAppNotifyDTO(Long satelliteId, Long stationId, Long id, Integer type, LocalDateTime startTime, LocalDateTime endTime) {
        this.satelliteId = satelliteId;
        this.stationId = stationId;
        this.id = id;
        this.type = type;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public static HyPlanAppNotifyDTO telemetryPlan(Long satelliteId, Long stationId, Long id, LocalDateTime startTime, LocalDateTime endTime) {
        return new HyPlanAppNotifyDTO(satelliteId, stationId, id, 1, startTime, endTime);
    }

    public static HyPlanAppNotifyDTO dataTransmissionTask(Long satelliteId, Long stationId, Long id, LocalDateTime startTime, LocalDateTime endTime) {
        return new HyPlanAppNotifyDTO(satelliteId, stationId, id, 1, startTime, endTime);
    }
}
