package com.ht.cloud.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class TaskPlanVO {

    /**
     * 任务圈次ID
     */
    private Long id;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * 遥测接收站点ID
     */
    private Long receiveStationId;

    /**
     * 指令发送站点ID
     */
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
    private LocalDateTime scheduledStartTime;

    /**
     * 计划结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledEndTime;

    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime actualStartTime;


    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime actualEndTime;

    /**
     * 任务类型
     */
    private Integer taskType;

    /**
     * 需要添加的指令列表详情
     */
    List<TaskPlanDetailVO> detailList;

    /**
     * 数传模式：顺序回放/按地址回放/视频回放
     */
    private Integer mode;

    /**
     * 数传速率
     */
    private Double transmissionRate;

    /**
     * 需要添加的指令模板
     */
    Map<String, String> templateConfig;

    /**
     * 模板ID
     */
    private Long templateId;

    /**
     * 圈次ID
     */
    private Long telemetryPlanId;

    /**
     * 值班人员b_user_id表id
     */
    private Long caretakerUserId;

    /**
     * 合并ID
     */
    private Long mergeId;

    /**
     * 圈次异常日志
     */
    private String errorLog;

    /**
     * 圈次值班日志
     */
    private String dutyLog;

    /**
     * 是否为上注圈次
     */
    private Boolean uploadFlag;
}
