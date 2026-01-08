package com.ht.cloud.model.dto.telemetry;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.vo.TaskPlanDetailVO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class SaveTelemetryPlanDto {

    /**
     * 圈次ID
     */
    private Long id;

    /**
     * b_satellite表id
     */
    @NotNull
    private Long satelliteId;

    /**
     * 遥测接收站点ID
     */
    @NotNull
    private Long receiveStationId;

    /**
     * 指令发送站点ID
     */
    @NotNull
    private Long sendStationId;

    /**
     * 最高仰角
     */
    private String maxElevation;

    /**
     * 最低仰角
     */
    private String minElevation;

    /**
     * 计划开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @NotNull
    private LocalDateTime scheduledStartTime;

    /**
     * 计划结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @NotNull
    private LocalDateTime scheduledEndTime;


    /**
     * 需要添加的指令列表详情
     */
    private List<TaskPlanDetailVO> detailList;

    /**
     * 值班人员b_user_id表id
     */
    private Long caretakerUserId;

    /**
     * 合并ID
     */
    private Long mergeId;

    /**
     * 实际开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime actualStartTime;

    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime actualEndTime;


    public BTelemetryPlan transEty() {
        BTelemetryPlan telemetryPlan = new BTelemetryPlan(id, receiveStationId, sendStationId, scheduledStartTime, scheduledEndTime, maxElevation, minElevation, caretakerUserId, satelliteId);
        telemetryPlan.setActualStartTime(actualStartTime);
        telemetryPlan.setActualEndTime(actualEndTime);
        return telemetryPlan;
    }

}
