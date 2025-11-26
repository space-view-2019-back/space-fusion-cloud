package com.ht.cloud.model.bo;

import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class InstructionTcpSendMessage {


    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 供应商ID
     */
    private Long providerId;

    /**
     * 指令原内容
     */
    private String rawContent;

    /**
     * 上注指令的遥测圈次指令id
     */
    private Long dataId;

    /**
     * 指令描述
     */
    private String description;

    /**
     * 上注指令的遥测圈次id
     */
    private Long telemetryPlanId;

    /**
     * 地面站ID
     */
    private BStation station;

    public InstructionTcpSendMessage(Long satelliteId, Long providerId, Long telemetryPlanId) {
        this.satelliteId = satelliteId;
        this.providerId = providerId;
        this.telemetryPlanId = telemetryPlanId;
    }

    public static InstructionTcpSendMessage transTcpVo(InstructionQueueMessage queueMessage) {
        return new InstructionTcpSendMessage(queueMessage.getSatelliteId(), queueMessage.getProviderId(), queueMessage.getTelemetryPlanId());
    }

    public void putInfo(String rawContent, RTelemetryPlanInstruction telemetryPlanInstruction) {
        this.rawContent = rawContent;
        this.description = telemetryPlanInstruction.getDescription();
        this.dataId = telemetryPlanInstruction.getId();
    }

    public String errorMsg() {
        return String.format("供应商【%s】,卫星[%s] 未匹配到运行Tcp", providerId, satelliteId);
    }

}
