package com.ht.cloud.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-18
 **/
@Schema(description = "成像分析条件请求参数")
@Data
public class ImagingAnalysisConditionDTO {
    @Schema(description = "前端target对应的唯一标识")
    /**
     * 前端target对应的唯一id
     */
    private String key;

    @Schema(description = "卫星ID", required = true, example = "1")
    /**
     * 卫星id
     */
    @NotNull(message = "卫星Id不能为空！")
    private Long satelliteId;

    @Schema(description = "卫星侧摆角（度）", example = "0.0")
    /**
     * 卫星侧摆角
     */
    private Double yawAngle;

    @Schema(description = "成像目标点或目标区域的GeoJson", required = true)
    /**
     * 成像目标点或目标区域的GeoJson
     */
    @NotNull(message = "分析目标不能为空！")
    private String target;

    @Schema(description = "规划开始时间", required = true, example = "2024-01-01 12:00:00")
    /**
     * 规划开始时间
     */
    @NotNull(message = "规划开始时间不能为空！")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledStartTime;

    @Schema(description = "规划结束时间", required = true, example = "2024-01-01 13:00:00")
    /**
     * 规划结束时间
     */
    @NotNull(message = "规划结束时间不能为空！")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledEndTime;
}
