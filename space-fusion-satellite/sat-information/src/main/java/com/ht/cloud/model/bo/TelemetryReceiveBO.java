package com.ht.cloud.model.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.ReceiveStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryReceiveBO implements Serializable {
    /**
     *
     */
    private static final long serialVersionUID = 1L;


    /**
     * 最后更新时间
     */
    @Builder.Default
    private long updateTime = System.currentTimeMillis();

    /**
     * 接收状态
     */
    private ReceiveStatusEnum status;

    /**
     * 卫星
     */
    private BSatellite satellite;

    /**
     * 供应商
     */
    private BProvider provider;

    /**
     * TCP 信息
     */
    private BProviderTcp providerTcp;

    /**
     * 开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Builder.Default
    private LocalDateTime startTime = LocalDateTime.now();

    /**
     * 圈次信息
     */
    private BTelemetryPlan currentPlan;

    /**
     * 数传信息
     */
    private BDataTransmissionTask currDataTask;

    /**
     * 地面站集合
     */
    @Builder.Default
    private Map<String, LocalDateTime> stationMap = new HashMap<>();

}
