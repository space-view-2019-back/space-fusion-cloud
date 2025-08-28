package com.ht.cloud.model.dto.queue;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.enums.QueueInsertType;
import com.ht.cloud.model.vo.InsertInstructionVo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class InsertQueueInstructionDTO extends QuerySatelliteDTO {

    /**
     * 圈次ID
     */
    @NotNull
    private Long telemetryPlanId;

    /**
     * 地面站ID（用于指定地面站）
     */
    @NotNull
    private Long stationId;


    @NotNull
    private QueueInsertType insertType;

    /**
     * 指令集合
     */
    @NotEmpty
    private List<InsertInstructionVo> instructionVos;

}