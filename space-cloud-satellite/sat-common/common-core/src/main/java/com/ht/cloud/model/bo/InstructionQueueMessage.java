package com.ht.cloud.model.bo;

import com.ht.cloud.model.enums.ThreadStatusEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class InstructionQueueMessage {

    /**
     * 供应商ID
     */
    private Long providerId;


    /**
     * 上注指令的遥测圈次id
     */
    private Long telemetryPlanId;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 队列状态
     */
    private ThreadStatusEnum threadStatus;

    public InstructionQueueMessage(Long providerId, Long telemetryPlanId, Long satelliteId) {
        this.providerId = providerId;
        this.telemetryPlanId = telemetryPlanId;
        this.satelliteId = satelliteId;
        this.threadStatus = ThreadStatusEnum.NORMAL;
    }


    public InstructionQueueMessage(Long telemetryPlanId, ThreadStatusEnum threadStatus) {
        this.telemetryPlanId = telemetryPlanId;
        this.threadStatus = threadStatus;
    }

    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }
}
