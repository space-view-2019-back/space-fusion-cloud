package com.ht.cloud.model.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "寰宇工作计划业务对象")
public class BWorkPlansBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 计划编号
     */
    @JsonProperty("taskid")
    @Schema(description = "计划编号")
    private Long taskId;

    /**
     * 任务名称
     */
    @JsonProperty("codename")
    @Schema(description = "任务名称")
    private String codeName;

    /**
     * 设备名称
     */
    @JsonProperty("devicename")
    @Schema(description = "设备名称")
    private String deviceName;

    /**
     * 跟踪开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @JsonProperty("starttime")
    @Schema(description = "跟踪开始时间")
    private LocalDateTime startTime;

    /**
     * 跟踪结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @JsonProperty("endtime")
    @Schema(description = "跟踪结束时间")
    private LocalDateTime endTime;

    /**
     * 工作类型
     */
    @JsonProperty("worktype")
    @Schema(description = "工作类型")
    private String workType;

    /**
     * 计划状态  固定填2
     */
    @Schema(description = "计划状态（固定填2）")
    private Integer status;

    /**
     * 计划类型 0：应急 1：普通
     */
    @JsonProperty("tasktype")
    @Schema(description = "计划类型（0-应急 1-普通）")
    private Integer taskType;

    /**
     * 圈号
     */
    @JsonProperty("circlenumber")
    @Schema(description = "圈号")
    private Long circleNumber;

    /**
     * 圈次类型 0：升圈 1：降圈
     */
    @JsonProperty("circletype")
    @Schema(description = "圈次类型（0-升圈 1-降圈）")
    private Integer circleType;

    /**
     * 最大仰角
     */
    @JsonProperty("maxangle")
    @Schema(description = "最大仰角")
    private String maxAngle;

}
