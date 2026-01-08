package com.ht.cloud.model.dto.telemetry;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Data
public class BatchCheckConflictPlanBO extends QuerySatelliteDTO {

    /**
     * 任务预计结束时间
     */
    @NotEmpty
    private List<CheckConflictPlanBO> conflictPlanBOList;
    
}
