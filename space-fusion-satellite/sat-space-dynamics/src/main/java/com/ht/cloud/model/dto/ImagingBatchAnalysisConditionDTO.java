package com.ht.cloud.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-18
 **/
@EqualsAndHashCode(callSuper = true)
@Data
public class ImagingBatchAnalysisConditionDTO extends QuerySatelliteDTO {

   private List<ImagingAnalysisConditionDTO> analysiList;

}
