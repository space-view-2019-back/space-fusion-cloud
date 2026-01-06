package com.ht.cloud.model.dto.tcp;

import com.ht.cloud.model.bo.InstructionQueueMessage;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.NettyOperEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestTcp {

    /**
     * 卫星ID
     */
    @Schema(description = "0-禁用, 1-启用")
    private NettyOperEnum nettyOperEnum;


}
