package com.wfms.bo.node;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.wfms.entity.BProcessNode;
import com.wfms.enums.HolidayType;
import com.wfms.enums.ProcessNodeGroupTypeEnum;
import com.wfms.util.CommonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 流程节点队列计算
 */
@Slf4j
@Data
@NoArgsConstructor
public class ProcessNodeLink {

    private boolean isShowAccess;

    /**
     * 头节点
     */
    private ProcessNodeInfo head;

    /**
     * 尾部节点
     */
    private ProcessNodeInfo tail;

    /**
     * 父级节点
     */
    private ProcessNodeInfo parentNode;

    public ProcessNodeLink(boolean isShowAccess) {
        this.isShowAccess = isShowAccess;
    }

    // 添加节点到链表尾部
    private void initNodeLink(Map<Long, BProcessNode> nextNodeMap, Map<Long, List<BProcessNode>> groupNodeMap) {
        ProcessNodeInfo nodeInfo = null;
        while (ObjectUtil.isNotNull(nodeInfo = findNextNode(tail.getProcessNode().getNextNodeId(), nextNodeMap))) {
            BProcessNode processNode = nodeInfo.getProcessNode();
            if (!ProcessNodeGroupTypeEnum.CARD.equals(processNode.getGroupType())) {
                List<BProcessNode> processNodeList = groupNodeMap.get(processNode.getId());
                if (CollectionUtil.isNotEmpty(processNodeList)) {
                    nodeInfo.setChildNodeLink(generateNodeLink(nodeInfo, Boolean.FALSE, processNodeList, groupNodeMap, isShowAccess));
                }
            }
            addNode(nodeInfo);
        }
    }


    // 添加节点到链表尾部
    public void addNode(ProcessNodeInfo nodeInfo) {
        nodeInfo.setNodeLink(this);
        tail.setNextNode(nodeInfo);
        nodeInfo.setPreNode(tail);
        tail = nodeInfo;
    }

    public ProcessNodeInfo findNextNode(Long nodeId, Map<Long, BProcessNode> nodeMap) {
        BProcessNode processNode = nodeMap.get(nodeId);
        if (ObjectUtil.isNull(processNode)) {
            return null;
        }
        /**
         * 1. 不判断接入状态
         * 2. 对接入状态的判断： A：必须接入 B：不能为里程碑
         */
        if (isShowAccess
                || (!isShowAccess && processNode.isCalcNode())) {
            return ProcessNodeInfo.nodeInfo(processNode);
        }
        return findNextNode(processNode.getNextNodeId(), nodeMap);
    }


    private void setHeader(ProcessNodeInfo nodeInfo, Map<Long, List<BProcessNode>> groupNodeMap) {
        head = nodeInfo;
        tail = nodeInfo;
        nodeInfo.setNodeLink(this);
        //这种情况，第一个节点就是分支
        if (!ProcessNodeGroupTypeEnum.CARD.equals(nodeInfo.getProcessNode().getGroupType())) {
            nodeInfo.setChildNodeLink(generateNodeLink(head, Boolean.FALSE, groupNodeMap.get(nodeInfo.getNodeId()), groupNodeMap, isShowAccess));
        }
    }

    public static ProcessNodeLink generateNodeLink(boolean isCalcMainNode, List<BProcessNode> processNodeList, boolean isShowAccess) {
        //分组节点
        Map<Long, List<BProcessNode>> groupNodeMap = processNodeList.stream().filter(item -> !item.isMainNode()).collect(Collectors.groupingBy(BProcessNode::getParentId));
        return generateNodeLink(null, isCalcMainNode, processNodeList, groupNodeMap, isShowAccess);
    }


    public Integer totalWorkDuration() {
        ProcessNodeInfo cardNodeItem = getHead();
        AtomicInteger workDuration = new AtomicInteger();
        while (cardNodeItem != null) {
            workDuration.addAndGet(cardNodeItem.getProcessNode().getWorkDuration());
            cardNodeItem = cardNodeItem.getNextNode();
        }
        return workDuration.get();
    }

    public ProcessNodeInfo findNode(Long nodeId) {
        ProcessNodeInfo cardNodeItem = getHead();
        while (cardNodeItem != null) {
            if (cardNodeItem.getNodeId().equals(nodeId)) {
                return cardNodeItem;
            }
            cardNodeItem = cardNodeItem.getNextNode();
        }
        return null;
    }

    private static ProcessNodeLink generateNodeLink(ProcessNodeInfo parentNode, boolean isCalcMainNode, List<BProcessNode> processNodeList, Map<Long, List<BProcessNode>> groupNodeMap, boolean isShowAccess) {
        ProcessNodeLink nodeLink = new ProcessNodeLink(isShowAccess);
        //找到主节点,可能是卡片和分支
        BProcessNode headerNode = processNodeList.stream().filter(item ->
                (!isCalcMainNode || item.isMainNode()) && ObjectUtil.isNull(item.getPreNodeId())).findFirst().get();
        //找到主节列表
        List<BProcessNode> calcProcessNodeList = processNodeList.stream().filter(item -> (!isCalcMainNode || item.isMainNode())).collect(Collectors.toList());
        Map<Long, BProcessNode> nextNodeMap = calcProcessNodeList.stream().collect(Collectors.toMap(BProcessNode::getId, Function.identity()));
        nodeLink.setHeader(ProcessNodeInfo.nodeInfo(headerNode), groupNodeMap);
        nodeLink.initNodeLink(nextNodeMap, groupNodeMap);
        nodeLink.setParentNode(parentNode);
        return nodeLink;
    }

    public void calcLinkEndTime(LocalDateTime endTime, List<HolidayType> holidayCfg, boolean isGroup) {
        // 往前推
        ProcessNodeInfo cardNodeItem = getTail();
        while (cardNodeItem != null) {
            BProcessNode processNode = cardNodeItem.getProcessNode();
            if (processNode.isCalcNode()) {
                processNode.setScheduledLastEndTime(endTime);
                processNode.setScheduledLastStartTime(CommonUtil.calcTime(endTime, processNode.getWorkDuration(), holidayCfg, Boolean.FALSE));
                // 前一个节点的最晚开始时间 = 上一个节点的最早开始时间
                if (!isGroup) {
                    endTime = processNode.getScheduledLastStartTime();
                }
                // 是group，但是节点是卡片的情况
                if(isGroup && ProcessNodeGroupTypeEnum.CARD.equals(processNode.getGroupType())){
                    endTime = processNode.getScheduledLastStartTime();
                }
                // 遍历
                if (!processNode.getGroupType().equals(ProcessNodeGroupTypeEnum.CARD)) {
                    // 计算分组需要的最晚结束、开始时间
                    cardNodeItem.getChildNodeLink().calcLinkEndTime(processNode.getScheduledLastEndTime(), holidayCfg, Boolean.TRUE);
                }
            }
            cardNodeItem = cardNodeItem.getPreNode();
        }
    }

    public void calcLinkEndTime(LocalDateTime endTime, List<HolidayType> holidayCfg) {
        calcLinkEndTime(endTime, holidayCfg, Boolean.FALSE);
    }

}
