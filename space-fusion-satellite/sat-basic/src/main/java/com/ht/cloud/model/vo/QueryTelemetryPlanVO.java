package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.QuerySatellitesDTO;
import com.ht.cloud.model.enums.TaskTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class QueryTelemetryPlanVO extends QuerySatellitesDTO {

    /**
     * 地面站ID
     */
    private Long stationId;

    /**
     * 圈次计划结束时间范围
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 圈次计划结束时间范围
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @NotNull
    private LocalDateTime endTime;

    /**
     * 任务类型
     * 1-测控任务
     * 2-数传任务
     * 3-成像任务
     */
    @NotNull
    private TaskTypeEnum missionType;

    /**
     * 是否过境
     */
    private Boolean isPass;

    /**
     * 分页信息
     */
    @NotNull
    private Page<Object> page;
}
