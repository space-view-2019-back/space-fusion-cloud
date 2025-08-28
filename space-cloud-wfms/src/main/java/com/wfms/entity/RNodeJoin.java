package com.wfms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.wfms.enums.NodeJoinType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-07-02
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RNodeJoin implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 目标节点ID
     */
    private Long tarNodeId;

    /**
     * 流程ID
     */
    private Long processId;

    private NodeJoinType joinType;

    /* 关联名，无意义 */
    @TableField(exist = false)
    private String joinName;

    public RNodeJoin(Long nodeId, Long tarNodeId, Long processId) {
        this.nodeId = nodeId;
        this.tarNodeId = tarNodeId;
        this.processId = processId;
    }

    public static RNodeJoin makeJoinNode(Long nodeId, Long tarNodeId, Long processId) {
        RNodeJoin nodeJoin = new RNodeJoin(nodeId, tarNodeId, processId);
        nodeJoin.setJoinType(NodeJoinType.JOIN_NODE);
        return nodeJoin;
    }

    public static RNodeJoin makeJoinProcess(Long nodeId, Long tarNodeId, Long processId) {
        RNodeJoin nodeJoin = new RNodeJoin(nodeId, tarNodeId, processId);
        nodeJoin.setJoinType(NodeJoinType.JOIN_PROCESS);
        return nodeJoin;
    }
}
