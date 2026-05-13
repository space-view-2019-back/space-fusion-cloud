package com.ht.cloud.model.dto.emposat;

import lombok.Data;

/**
 * 卫星任务修改请求体
 * 接口路径: POST /traceplan/external/traceplan/changeTaskInfo
 */
@Data
public class TaskModifyDTO {

    /**
     * 任务id（必选）
     */
    private String id;

    /**
     * 开始时间，北京时，例：2024-05-10 10:14:33（可选）
     */
    private String startTime;

    /**
     * 结束时间，北京时，例：2024-05-10 10:14:33（可选）
     */
    private String endTime;

    /**
     * 任务类型（必选），可选值：1-测控、2-遥测、3-数传、4-测控数传、5-低速数传、6-馈电模式
     */
    private Integer taskType;

    /**
     * 任务频段信息（必选），可选值：1-X、2-S、3-C、4-Ka、5-UV
     */
    private String taskFreqBand;

    /**
     * 任务描述（可选）
     */
    private String taskBrief;

    /**
     * 测控码速率（可选）
     */
    private String bbeCodeRate;

    /**
     * 数传码速率（可选）
     */
    private String ddtCodeRate;

    /**
     * 通道号（可选），数传所用的通道号：0-通道1、1-通道2、2-双通道
     */
    private String channelNo;
}
