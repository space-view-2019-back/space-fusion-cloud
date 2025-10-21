package com.wfms.bo.node;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.wfms.entity.BProcessNode;
import com.wfms.enums.HolidayType;
import com.wfms.enums.ProcessNodeGroupTypeEnum;
import com.wfms.util.CommonUtil;
import com.wfms.util.JacksonUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;


/**
 * 流程节点队列计算
 */
@Slf4j
@Data
@NoArgsConstructor
@EqualsAndHashCode(exclude = {"processNode"})
public class ProcessNodeInfo {

    private String nodeName;

    private Long nodeId;

    /**
     * 节点信息
     */
    private BProcessNode processNode;

    /**
     * 上一个节点
     */
    private ProcessNodeInfo preNode;

    /**
     * 下一个节点
     */
    private ProcessNodeInfo nextNode;


    /**
     * 归属的节点列表，双向绑定便于查询
     */
    private ProcessNodeLink nodeLink;


    /* =========（主要用于分支，分组的嵌套） =========*/

    /**
     * 子链表
     */
    private ProcessNodeLink childNodeLink;


    public ProcessNodeInfo(BProcessNode processNode) {
        this.processNode = processNode;
        this.nodeName = processNode.getName();
        this.nodeId = processNode.getId();
    }

    public static ProcessNodeInfo nodeInfo(BProcessNode processNode) {
        ProcessNodeInfo processNodeInfo = new ProcessNodeInfo(processNode);
        processNode.setNodeInfo(processNodeInfo);
        return processNodeInfo;
    }

    /**
     * 设置分组的最大值时间，并设置分组的时间范围信息(分组节点使用)
     *
     * @param holidayCfg
     */
    public void calcBreachNodeTime(List<HolidayType> holidayCfg) {
        ProcessNodeInfo groupNode = this;
        // 分组首节点
        ProcessNodeInfo groupNodeItem = groupNode.getNodeLink().getHead();

        LocalDateTime maxTime = groupNodeItem.getProcessNode().getScheduledEndTime();
        while (groupNodeItem != null) {
            LocalDateTime nodeTime = groupNodeItem.getProcessNode().getScheduledEndTime();
            maxTime = nodeTime.isAfter(maxTime) ? nodeTime : maxTime;
            groupNodeItem = groupNodeItem.getNextNode();
        }

        AtomicInteger maxTotalWork = new AtomicInteger(0);
        groupNodeItem = groupNode.getNodeLink().getHead();

        while (groupNodeItem != null) {
            groupNodeItem.getProcessNode().setWorkDuration(groupNodeItem.getChildNodeLink().totalWorkDuration());
            // 计算分组最早和最晚时间
            Integer curTotalWork = groupNodeItem.getChildNodeLink().totalWorkDuration();
            groupNodeItem.getProcessNode().setWorkDuration(curTotalWork);
            if (maxTotalWork.get() < curTotalWork) {
                maxTotalWork.set(curTotalWork);
            }
            groupNodeItem = groupNodeItem.getNextNode();
        }
        //设置分支的时间信息
        BProcessNode breachNode = groupNode.getNodeLink().getParentNode().getProcessNode();
        breachNode.setScheduledStartTime(groupNode.getProcessNode().getScheduledStartTime());
        breachNode.setScheduledEndTime(maxTime);

        breachNode.setScheduledLastStartTime(breachNode.getScheduledStartTime());
        breachNode.setScheduledLastEndTime(breachNode.getScheduledEndTime());

        breachNode.setWorkDuration(maxTotalWork.get());
    }

    /**
     * 时间补齐，用在有时间更改的卡片节点上
     *
     * @param holidayCfg
     */
    public void calcLinkNodeTime(List<HolidayType> holidayCfg, int betweenHour, boolean calcStartTime, boolean skipCurNode) {
        if (!skipCurNode) {
            //当前节点设置
            setTimeInfo(getProcessNode().getScheduledStartTime(), getProcessNode(), betweenHour, holidayCfg, calcStartTime);
        }
        calcAfterNodeTime(holidayCfg, betweenHour);
    }

    public void calcAfterNodeTime(List<HolidayType> holidayCfg, int betweenHour) {
        //找到计划起始时间不一致的队列，并将其补充完整
        ProcessNodeInfo cardNodeItem = getNextNode();
        while (cardNodeItem != null) {
            BProcessNode processNode = cardNodeItem.getProcessNode();
            LocalDateTime nodeStartTime = processNode.getScheduledStartTime();
            //进行时间补
            if (ProcessNodeGroupTypeEnum.BRANCH.equals(processNode.getGroupType())) {
                cardNodeItem.calcCurBreachNodeTime(Boolean.FALSE, null, betweenHour, holidayCfg);
            } else {
                setTimeInfo(nodeStartTime, processNode, betweenHour, holidayCfg, Boolean.TRUE);
            }
            cardNodeItem = cardNodeItem.getNextNode();
        }
    }


    public void calcBreachNodeTime(List<HolidayType> holidayCfg, int betweenHour) {
        calcCurBreachNodeTime(Boolean.FALSE, null, betweenHour, holidayCfg);
        // 找到计划起始时间不一致的队列，并将其补充完整
        calcAfterNodeTime(holidayCfg, betweenHour);
    }

    /**
     * 计算当前分组下的节点时间，并设置分组的最后结束时间（给分支节点使用）
     *
     * @param calcAfterNode 计算当前分支之后的节点
     * @param betweenHour
     * @param holidayCfg
     * @param calcNodeCard  指定节点，只会计算当前分组和之后的节点
     */
    public void calcCurBreachNodeTime(boolean calcAfterNode, ProcessNodeInfo calcNodeCard, int betweenHour, List<HolidayType> holidayCfg) {
        //先拿到分支
        ProcessNodeLink groupLink = getChildNodeLink();
        boolean isCalcAssNode = ObjectUtil.isNotNull(calcNodeCard);
        //找到要计算的分组
        ProcessNodeInfo groupNodeItem = isCalcAssNode ? calcNodeCard.getNodeLink().getParentNode() : groupLink.getHead();
        while (groupNodeItem != null) {
            //设置分组下的第一个节点（或者指定节点后），在进行递归
            ProcessNodeInfo cardNode = isCalcAssNode ? calcNodeCard : groupNodeItem.getChildNodeLink().getHead();
            cardNode.calcLinkNodeTime(holidayCfg, betweenHour, !isCalcAssNode, Boolean.FALSE);

            groupNodeItem = isCalcAssNode ? null : groupNodeItem.getNextNode();
        }
        // 重新拿出来当前group
        ProcessNodeInfo groupNodeItemCalTime = isCalcAssNode ? calcNodeCard.getNodeLink().getParentNode() : groupLink.getHead();
        // 计算group的最早和最晚
        calGroupTime(groupNodeItemCalTime);
        LocalDateTime beforeBreachTime = groupLink.getHead().getNodeLink().getParentNode().getProcessNode().getScheduledEndTime();
        //分组时间设置
        groupLink.getHead().calcBreachNodeTime(holidayCfg);
        if (calcAfterNode) {
            LocalDateTime afterBreachTime = groupLink.getHead().getNodeLink().getParentNode().getProcessNode().getScheduledEndTime();
            int breachHour = CommonUtil.calcBetweenHour(beforeBreachTime, afterBreachTime, holidayCfg);
            //后置节点处理
            calcAfterNodeTime(holidayCfg, breachHour);
        }
    }

    private static void calGroupTime(ProcessNodeInfo groupNodeItem) {
        //计算完之后设置分组的结束时间
        BProcessNode tailNode = groupNodeItem.getChildNodeLink().getTail().getProcessNode(), groupNode = groupNodeItem.getProcessNode();
        BProcessNode headNode = groupNodeItem.getChildNodeLink().getHead().getProcessNode();
        groupNode.setScheduledEndTime(tailNode.getScheduledEndTime());
        groupNode.setScheduledStartTime(headNode.getScheduledStartTime());

        groupNode.setScheduledLastStartTime(headNode.getScheduledLastStartTime());
        groupNode.setScheduledLastEndTime(tailNode.getScheduledLastEndTime());
    }

    private void setTimeInfo(LocalDateTime dateTime, BProcessNode processNode, int betweenHour, List<HolidayType> holidayCfg, boolean calcStartTime) {
        boolean isPlus = betweenHour > 0 ? true : false;
        betweenHour = Math.abs(betweenHour);
        if (StrUtil.isBlank(processNode.getJoinTimeInfo())) {
            //非关联节点处理
            if (calcStartTime) {
                processNode.setScheduledStartTime(CommonUtil.calcTime(dateTime, betweenHour, holidayCfg, isPlus));
            }
            processNode.setScheduledEndTime(CommonUtil.calcTime(processNode.getScheduledStartTime(), processNode.getWorkDuration(), holidayCfg, Boolean.TRUE));
        } else {
            //关联节点处理
            JoinTimeInfo joinTimeInfo = JacksonUtil.parseObject(processNode.getJoinTimeInfo(), JoinTimeInfo.class);
            LocalDateTime scheduledStartTime = joinTimeInfo.getCacheTime();
            if (calcStartTime) {
                scheduledStartTime = CommonUtil.calcTime(scheduledStartTime, betweenHour, holidayCfg, isPlus);
            }
            LocalDateTime minStartTime = joinTimeInfo.getStartTime(), maxEndTime = joinTimeInfo.getEndTime();

            boolean isBeforeTimeNode = false;
            //取时间最大包络
            if (scheduledStartTime.isAfter(maxEndTime)) {
                //如：当前时间是6.2-6.3，关联的时间点为2.8-2.10，哪么这个节点的时间就应该为2.8-2.10
                if (scheduledStartTime.isAfter(minStartTime)) {
                    isBeforeTimeNode = true;
                }
            } else {
                if (scheduledStartTime.isAfter(minStartTime)) {
                    //如：当前时间是6.2-6.3，关联的时间点为6.8-9.10，这个节点的时间就应该为6.2-9.10
                    maxEndTime = scheduledStartTime;
                } else {
                    //如：当前时间是2.2-6.3，关联的时间点为6.8-9.10，这个节点的时间就应该为2.2-9.10
                    minStartTime = scheduledStartTime;
                }
            }
            joinTimeInfo.setCacheTime(scheduledStartTime);
            processNode.setJoinTimeInfo(joinTimeInfo.toJson());
            if (isBeforeTimeNode) {
                processNode.setWorkDuration(0);
                processNode.setScheduledStartTime(joinTimeInfo.getStartTime());
                processNode.setScheduledEndTime(joinTimeInfo.getEndTime());
            } else {
                //补齐空缺时间
                int startBetHour = CommonUtil.calcBetweenHour(minStartTime, maxEndTime, holidayCfg);
                processNode.setWorkDuration(startBetHour);
                processNode.setScheduledStartTime(minStartTime);
                processNode.setScheduledEndTime(maxEndTime);
            }
        }
        processNode.setScheduledLastStartTime(processNode.getScheduledStartTime());
        processNode.setScheduledLastEndTime(processNode.getScheduledEndTime());
    }


    /**
     * 获取当前节点之后的所有卡片ID信息
     *
     * @return
     */
    public List<Long> getAllNextNodeIds() {
        return getAllNodeIds(getNextNode());
    }

    private List<Long> getAllNodeIds(ProcessNodeInfo preNode) {
        List<Long> idList = new ArrayList<>();
        ProcessNodeInfo cardNodeItem = preNode;
        while (cardNodeItem != null) {
            if (ProcessNodeGroupTypeEnum.BRANCH.equals(processNode.getGroupType())) {
                //先拿到分支
                ProcessNodeLink groupLink = processNode.getNodeInfo().getChildNodeLink();
                ProcessNodeInfo groupNodeItem = groupLink.getHead();
                while (groupNodeItem != null) {
                    //设置分组下的第一个节点，在进行递归
                    ProcessNodeInfo cardNode = groupNodeItem.getChildNodeLink().getHead();
                    idList.add(cardNode.getProcessNode().getId());
                    idList.addAll(cardNode.getAllNextNodeIds());
                    groupNodeItem = groupNodeItem.getNextNode();
                }
            } else {
                idList.add(cardNodeItem.getProcessNode().getId());
            }
            cardNodeItem = cardNodeItem.getNextNode();
        }
        return idList;
    }

    public List<Long> getAllNodeIds() {
        return getAllNodeIds(nodeLink.getHead());
    }

    public List<BProcessNode> getSameLevelNodes() {
        List<BProcessNode> nodeList = new ArrayList<>();
        ProcessNodeInfo cardNodeItem = nodeLink.getHead();
        while (cardNodeItem != null) {
            nodeList.add(cardNodeItem.getProcessNode());
            cardNodeItem = cardNodeItem.getNextNode();
        }
        return nodeList;
    }

    public BProcessNode checkAndGetPreNode(LocalDateTime dateTime) {
        BProcessNode checkNode = getProcessNode();
        if (!getProcessNode().isCalcNode()) {
            checkNode = getCalcNode(Boolean.FALSE);
        }
        if (ObjectUtil.isNull(checkNode)) {
            return new BProcessNode(dateTime, dateTime);
        }
        return checkNode;
    }

    public BProcessNode checkAndGetHeaderNode() {
        BProcessNode checkNode = getProcessNode();
        if (!getProcessNode().isCalcNode()) {
            checkNode = getCalcNode(Boolean.TRUE);
        }
        return checkNode;
    }

    public BProcessNode getCalcNode(boolean isNext) {
        ProcessNodeInfo nodeInfo = isNext ? nextNode : preNode;
        while (nodeInfo != null) {
            if (nodeInfo.getProcessNode().isCalcNode()) {
                return nodeInfo.getProcessNode();
            }
            nodeInfo = isNext ? nextNode : preNode;
        }
        return null;
    }
}
