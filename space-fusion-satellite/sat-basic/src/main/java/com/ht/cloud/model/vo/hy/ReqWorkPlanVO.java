package com.ht.cloud.model.vo.hy;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "寰宇工作计划请求参数")
public class ReqWorkPlanVO {

    @Schema(description = "卫星两行根数代号")
    private String satelliteCatlogNum;

    @JsonIgnore
    @Schema(hidden = true)
    private Long satelliteId;

    /**
     * 计划结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "计划开始时间")
    private LocalDateTime startTime;

    /**
     * 计划开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "计划结束时间")
    private LocalDateTime endTime;

}
