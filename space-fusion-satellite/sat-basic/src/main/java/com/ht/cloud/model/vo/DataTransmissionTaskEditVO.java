package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BInstructionTemplate;
import lombok.Data;

import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 用于数传任务的VO
 * @author: JiachengLai
 * @create: 2021-08-26
 **/

@Data
public class DataTransmissionTaskEditVO extends QuerySatelliteDTO {

    /**
     * 前端预设的雪花id
     */
    private Long presetId;

    /**
     * 数传任务对象
     */
    private BDataTransmissionTask dataTransmissionTask;

    /**
     * 是否需要生成数传指令
     */
    private Boolean isNeedInstruction = false;

    /**
     * 数传指令模板
     */
    private BInstructionTemplate instructionTemplate;

    /**
     * 数传指令模板配置
     */
    private Map<Long, String> templateOptions;

    /**
     * 分页条件
     */
    private Page<BDataTransmissionTask> page;
}
