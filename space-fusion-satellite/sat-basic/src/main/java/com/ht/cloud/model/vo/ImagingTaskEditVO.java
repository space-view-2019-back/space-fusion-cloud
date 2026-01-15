package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BImagingTask;
import com.ht.cloud.model.entity.BInstructionTemplate;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.annotation.TypeAlias;

import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 用于成像任务的VO
 * @author: JiachengLai
 * @create: 2021-08-26
 **/

@EqualsAndHashCode(callSuper = true)
@Data
public class ImagingTaskEditVO extends QuerySatelliteDTO {

    /**
     * 前端预设的雪花id
     */
    private Long presetId;

    /**
     * BImagingTask对象
     */
    private BImagingTask imagingTask;

    /**
     * 是否需要生成数传指令
     */
    private Boolean isNeedInstruction = false;

    /**
     * 数传指令模板配置
     */
    private Map<Long, String> templateOptions;

    /**
     * 数传指令模板id
     */
    private BInstructionTemplate instructionTemplate;

    /**
     * 分页条件
     */
    private Page<BImagingTask> page;
}
