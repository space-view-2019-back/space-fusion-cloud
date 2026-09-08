package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BInstructionTemplate;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 用于数传任务的VO
 * @author: JiachengLai
 * @create: 2021-08-26
 **/

@Data
@Schema(description = "数传任务编辑请求参数")
public class DataTransmissionTaskEditVO extends QuerySatelliteDTO {

    /**
     * 前端预设的雪花id
     */
    @Schema(description = "前端预设的雪花ID")
    private Long presetId;

    /**
     * 数传任务对象
     */
    @Schema(description = "数传任务对象")
    private BDataTransmissionTask dataTransmissionTask;

    /**
     * 是否需要生成数传指令
     */
    @Schema(description = "是否需要生成数传指令")
    private Boolean isNeedInstruction = false;

    /**
     * 数传指令模板
     */
    @Schema(description = "数传指令模板")
    private BInstructionTemplate instructionTemplate;

    /**
     * 数传指令模板配置
     */
    @Schema(description = "数传指令模板配置项")
    private Map<Long, String> templateOptions;

    /**
     * 分页条件
     */
    @Schema(description = "分页条件")
    private Page<BDataTransmissionTask> page;
}
