package com.ht.cloud.model.dto.ins;

import com.ht.cloud.model.enums.OperateType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GetOperateUser {

    private Long dataId;

    @NotNull(message = "卫星ID不能为空")
    private Long satelliteId;

    @NotNull(message = "操作类型")
    private OperateType operateType;

}
