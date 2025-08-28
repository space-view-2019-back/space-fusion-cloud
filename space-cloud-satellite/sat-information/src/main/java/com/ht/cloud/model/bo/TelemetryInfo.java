package com.ht.cloud.model.bo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class TelemetryInfo implements Serializable {
    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 卫星名称（中文）
     */
    private String satelliteName;

    /**
     * 供应商名称（中文）
     */
    private String providerName;

    public TelemetryInfo(String providerName) {
        super();
        this.providerName = providerName;
    }

    public TelemetryInfo(LocalDateTime startTime, LocalDateTime endTime, String satelliteName, String providerName) {
        super();
        this.startTime = startTime;
        this.endTime = endTime;
        this.satelliteName = satelliteName;
        this.providerName = providerName;
    }

}
