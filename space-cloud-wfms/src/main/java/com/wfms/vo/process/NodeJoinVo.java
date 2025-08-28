package com.wfms.vo.process;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wfms.enums.NodeJoinType;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@NoArgsConstructor
public class NodeJoinVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点ID
     */
    @JsonIgnore
    private Long nodeId;

    /**
     * 关联类型
     */
    @JsonIgnore
    private NodeJoinType joinType;

    /**
     * 流程节点ID
     */
    @JsonIgnore
    private Long processId;

    /**
     * 目标节点ID
     */
    private Long tarNodeId;

    /**
     * 关联名称
     */
    private String joinName;

}
