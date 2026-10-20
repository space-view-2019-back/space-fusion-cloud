package com.ht.cloud.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BTaskData;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 任务数据查询DTO
 * @author: JiachengLai
 * @create: 2022-04-28
 **/

@Data
public class TaskDataQueryDTO extends QuerySatelliteDTO {


    /**
     * 数据类型
     */
    private TaskDataTypeEnum taskDataType;

    /**
     * 状态类型
     */
    private TaskDataStatusEnum taskDataStatus;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @NotNull
    private   LocalDateTime startTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @NotNull
    private   LocalDateTime endTime;

    /**
     * 分页条件
     */
    private Page<BTaskData> page;
}
