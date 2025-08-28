package com.ht.cloud.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-18
 **/
@Data
public class ImagingAnalysisConditionDTO {
    /**
     * 前端target对应的唯一id
     */
    private String key;

    /**
     * 卫星id
     */
    @NotNull(message = "卫星Id不能为空！")
    private Long satelliteId;

    /**
     * 卫星侧摆角
     */
    private Double yawAngle;

    /**
     * 成像目标点或目标区域的GeoJson
     */
    @NotNull(message = "分析目标不能为空！")
    private String target;

    /**
     * 规划开始时间
     */
    @NotNull(message = "规划开始时间不能为空！")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledStartTime;

    /**
     * 规划结束时间
     */
    @NotNull(message = "规划结束时间不能为空！")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledEndTime;
}
