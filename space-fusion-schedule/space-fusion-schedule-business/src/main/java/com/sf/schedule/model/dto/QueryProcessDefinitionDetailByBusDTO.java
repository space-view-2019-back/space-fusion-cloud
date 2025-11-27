package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.ProcessBusTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QueryProcessDefinitionDetailByBusDTO {
    /**
     * 业务ID
     */
    @NotNull(message = "业务ID不能为空")
    private Long busId;

    /**
     * 业务类型
     */
    @NotNull(message = "业务类型不能为空")
    private ProcessBusTypeEnum busType;
}
