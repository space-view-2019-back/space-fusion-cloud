package com.ht.cloud.model.bo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SatelliteLogInfoBO {
    private Long satelliteId;
    private String satelliteName;
    private String action;
    private LocalDateTime time;

    public SatelliteLogInfoBO(Long satelliteId, String satelliteName, String action, LocalDateTime time) {
        super();
        this.satelliteId = satelliteId;
        this.satelliteName = satelliteName;
        this.action = action;
        this.time = time;
    }

    public SatelliteLogInfoBO(Long satelliteId, String action) {
        super();
        this.satelliteId = satelliteId;
        this.action = action;
    }
}
