package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 任务数据文件下载DTO
 */
@Data
@NoArgsConstructor
public class TaskDataDownloadDTO extends QuerySatelliteDTO{

    /**
     * 任务数据ID
     */
    @NotNull(message = "任务数据ID不能为空")
    private Long dataId;

}
