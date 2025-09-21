package com.wfms.dto.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryNodeListDTO {

    @ApiModelProperty(value = "数据ID")
    @NotNull(message = "数据ID")
    private Long dataId;

    @ApiModelProperty(value = "是否为节点关联查询")
    private boolean isNode;

    public boolean isJoin(Long checkId) {
        if (isNode) {
            return dataId.equals(checkId);
        }
        return false;
    }
}
