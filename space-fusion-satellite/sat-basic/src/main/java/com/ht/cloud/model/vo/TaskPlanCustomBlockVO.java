package com.ht.cloud.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "任务计划自定义数据块")
public class TaskPlanCustomBlockVO {

    /**
     * 数据块内容
     */
    @Schema(description = "数据块内容")
    String content;

    /**
     * 数据块描述
     */
    @Schema(description = "数据块描述")
    String description;

}
