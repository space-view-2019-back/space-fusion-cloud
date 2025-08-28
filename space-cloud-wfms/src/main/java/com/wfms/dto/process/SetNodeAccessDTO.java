package com.wfms.dto.process;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SetNodeAccessDTO {

    /**
     * 主键-int8雪花算法
     */
    @ApiModelProperty("节点ID")
    private Long nodeId;

    /**
     * 预计工期（小时）
     */
    @ApiModelProperty("接入状态（1 接入 0 不接入）")
    private Integer accessStatus;
}
