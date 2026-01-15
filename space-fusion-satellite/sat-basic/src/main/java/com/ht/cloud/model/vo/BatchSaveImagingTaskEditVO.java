package com.ht.cloud.model.vo;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.QuerySatellitesDTO;
import com.ht.cloud.model.entity.BImagingTask;
import com.ht.cloud.model.entity.BInstructionTemplate;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 用于成像任务的VO
 * @author: JiachengLai
 * @create: 2021-08-26
 **/

@EqualsAndHashCode(callSuper = true)
@Data
public class BatchSaveImagingTaskEditVO extends QuerySatelliteDTO {
    /**
     * BImagingTask对象
     */
    @NotEmpty
    private List<ImagingTaskEditVO> imagingTaskList;

}
