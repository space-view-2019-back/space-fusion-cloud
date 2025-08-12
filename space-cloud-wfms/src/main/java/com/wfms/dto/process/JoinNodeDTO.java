package com.wfms.dto.process;

import com.wfms.entity.RNodeJoin;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class JoinNodeDTO {

    /**
     * 主键-int8雪花算法
     */
    @ApiModelProperty("节点ID(主)")
    @NotNull
    private Long nodeId;


    @ApiModelProperty("关联节点ID")
    @NotNull
    private Long joinNodeId;

    @ApiModelProperty("是否为添加关联")
    @NotNull
    boolean add;

    public RNodeJoin transJoin(Long processId) {
        return RNodeJoin.makeJoinNode(nodeId, joinNodeId, processId);
    }
}
