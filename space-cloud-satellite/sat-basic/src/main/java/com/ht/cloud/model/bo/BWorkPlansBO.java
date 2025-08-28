package com.ht.cloud.model.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2021-07-20
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BWorkPlansBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 计划编号
     */
    @JsonProperty("taskid")
    private Long taskId;

    /**
     * 任务名称
     */
    @JsonProperty("codename")
    private String codeName;

    /**
     * 设备名称
     */
    @JsonProperty("devicename")
    private String deviceName;

    /**
     * 跟踪开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @JsonProperty("starttime")
    private LocalDateTime startTime;

    /**
     * 跟踪结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @JsonProperty("endtime")
    private LocalDateTime endTime;

    /**
     * 工作类型
     */
    @JsonProperty("worktype")
    private String workType;

    /**
     * 计划状态  固定填2
     */
    private Integer status;

    /**
     * 计划类型 0：应急 1：普通
     */
    @JsonProperty("tasktype")
    private Integer taskType;

    /**
     * 圈号
     */
    @JsonProperty("circlenumber")
    private Long circleNumber;

    /**
     * 圈次类型 0：升圈 1：降圈
     */
    @JsonProperty("circletype")
    private Integer circleType;

    /**
     * 最大仰角
     */
    @JsonProperty("maxangle")
    private String maxAngle;

}
