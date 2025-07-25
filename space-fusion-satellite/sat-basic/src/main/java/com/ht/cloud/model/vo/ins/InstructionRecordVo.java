package com.ht.cloud.model.vo.ins;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.List;

@Data
@NoArgsConstructor
public class InstructionRecordVo {

    /**
     * 指令ID
     */
    @JsonIgnore
    private Long insId;

    /**
     * 星上时间
     */
    private Timestamp satelliteTime;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 发送人
     */
    private String sendAt;

    /**
     * 指令名称
     */
    private String insInfo;

    /**
     * 圈次代号
     */
    private String telemetryCode;

    /**
     * 指令上注详情
     */
    private List<STelemetryPlanInstructionLog> sendLogList;

    public InstructionRecordVo(Timestamp satelliteTime) {
        this.satelliteTime = satelliteTime;
    }
}
