package com.wfms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.RNodeJoin;
import com.wfms.vo.process.NodeJoinVo;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-07-02
 */
public interface IRNodeJoinService extends IService<RNodeJoin> {

    /**
     * * 返回以下关联信息的集合：(1个节点不允许关联了其他的节点，又被其他节点关联，这样会死循环，还要做死循环监测，目前先不支持他)
     * * 1.当前主流程被关联的信息
     * * 2.当前流程节点关联到其他流程节点的信息
     * * 3.当前流程节点被关联到其他流程节点的信息
     *
     * @param processId
     * @return
     */
    Map<Long, List<NodeJoinVo>> getNodeJoinMap(Long processId);

    /**
     * 计算当前节点个所关联的所有节点信息的总时长跨度，与当前节点时长的跨度
     */
    void calcNodeJoinInfo(BProcessNode calcNode, boolean isAdd);


    boolean canJoinNode(Long nodeId, Long joinNodeId);

    boolean canMoveNode(Long nodeId);

    /**
     * * 返回以下关联信息的集合,用于计算关联信息：
     * * 1.当前主流程被关联的信息
     * * 2.当前流程节点被关联到其他流程节点的信息
     *
     * @param processId
     * @return
     */
    Map<Long, List<NodeJoinVo>> getCalcNodeJoinMap(Long processId);

    List<Long> getSubProcessId(List<Long> processIdList);
}
