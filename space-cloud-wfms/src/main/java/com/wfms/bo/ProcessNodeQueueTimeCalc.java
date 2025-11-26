package com.wfms.bo;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.wfms.bo.node.ProcessNodeInfo;
import com.wfms.bo.node.ProcessNodeLink;
import com.wfms.entity.BProcess;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.RNodeJoin;
import com.wfms.enums.HolidayType;
import com.wfms.enums.NodeCalcType;
import com.wfms.enums.NodeJoinType;
import com.wfms.enums.ProcessNodeGroupTypeEnum;
import com.wfms.service.IBProcessNodeService;
import com.wfms.service.IBProcessService;
import com.wfms.service.IRNodeJoinService;
import com.wfms.util.CommonUtil;
import com.wfms.util.JacksonUtil;
import com.wfms.vo.process.NodeJoinVo;
import com.wfms.vo.process.ProcessTimeVo;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 流程节点队列计算
 */
@Slf4j
@NoArgsConstructor
public class ProcessNodeQueueTimeCalc {

    private IBProcessService processService;

    private IBProcessNodeService processNodeService;
    private IRNodeJoinService nodeJoinService;

    @Setter
    private Long processId;

    @Setter
    private Long processNodeId;

    private BProcess process;

    private RNodeJoin processJoin;

    @Setter
    private Integer calcHour;

    /**
     * 是否来自于关联计算
     */
    @Setter
    boolean isFromSubNodeJoin;

    private List<HolidayType> holidayCfg;

    /**
     * 用于更新使用
     */
    private List<BProcessNode> processNodeList;

    /**
     * 用于对比使用（针对于关联）
     */
    private Map<Long, BProcessNode> srcProcessNodeMap;

    /**
     * 用于对比使用（针对于关联）
     */
    private BProcess srcBProcess;
    /**
     * 默认空节点
     */
    private BProcessNode defEmptyProcessNode;

    /**
     * 流程更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 计算类型
     */
    @Setter
    private NodeCalcType nodeCalcType;

    /**
     * 节点列表
     */
    @Getter
    private ProcessNodeLink processNodeLink;

    /**
     * 计算的流程节点
     */
    private BProcessNode curCalcNode;

    /**
     * 接入状态设置
     */
    @Setter
    private Integer calcAccess;

    public ProcessNodeQueueTimeCalc(Long processId, NodeCalcType nodeCalcType) {
        this.processId = processId;
        this.nodeCalcType = nodeCalcType;
        initLinkQueue(Boolean.TRUE);
    }

    public static ProcessNodeQueueTimeCalc makeCalcAccess(Integer calcAccess, BProcessNode processNode) {
        ProcessNodeQueueTimeCalc nodeCalc = new ProcessNodeQueueTimeCalc();
        nodeCalc.setCalcAccess(calcAccess);
        nodeCalc.setProcessNodeId(processNode.getId());
        nodeCalc.setProcessId(processNode.getProcessId());
        nodeCalc.setNodeCalcType(NodeCalcType.ACCESS_CALC);
        return nodeCalc;
    }

    public static ProcessNodeQueueTimeCalc makeCalcHour(Integer calcHour, BProcessNode processNode) {
        return makeCalcHour(calcHour, processNode.getProcessId(), processNode.getId());
    }

    public static ProcessNodeQueueTimeCalc makeCalcHour(Integer calcHour, Long processId, Long processNodeId) {
        return makeCalcHour(calcHour, processId, processNodeId, Boolean.FALSE);
    }

    public static ProcessNodeQueueTimeCalc makeCalcHour(Integer calcHour, Long processId, Long processNodeId, boolean isFromJoin) {
        ProcessNodeQueueTimeCalc nodeCalc = new ProcessNodeQueueTimeCalc();
        nodeCalc.setCalcHour(calcHour);
        nodeCalc.setProcessId(processId);
        nodeCalc.setProcessNodeId(processNodeId);
        nodeCalc.setFromSubNodeJoin(isFromJoin);
        nodeCalc.setNodeCalcType(NodeCalcType.WORK_TIME_CALC);
        return nodeCalc;
    }

    public static ProcessNodeQueueTimeCalc makeQueueChange(Integer calcHour, Long processId) {
        return makeQueueChange(calcHour, processId, Boolean.FALSE);
    }

    public static ProcessNodeQueueTimeCalc makeQueueChange(Integer calcHour, Long processId, boolean onlyCalcEndTime) {
        ProcessNodeQueueTimeCalc nodeCalc = new ProcessNodeQueueTimeCalc();
        nodeCalc.setCalcHour(calcHour);
        nodeCalc.setProcessId(processId);
        nodeCalc.setNodeCalcType(onlyCalcEndTime ? NodeCalcType.QUEUE_END_TIME_CHANGE_CALC : NodeCalcType.QUEUE_CHANGE_CALC);
        log.info("队列时间变跟==>>>> {}", calcHour);
        return nodeCalc;
    }

    public static ProcessNodeQueueTimeCalc makeRemoveNode(BProcessNode removeNode, BProcessNode nextNode) {
        //这里的nextNode并不可靠，所以不拿他做实际业务
        if (!CommonUtil.isAccess(removeNode.getAccessStatus())
                || removeNode.getWorkDuration() == 0) {
            //无需节点计算变动
            return null;
        }
        ProcessNodeQueueTimeCalc nodeCalc = new ProcessNodeQueueTimeCalc();
        nodeCalc.setProcessId(removeNode.getProcessId());
        nodeCalc.setProcessNodeId(removeNode.getId());
        nodeCalc.setNodeCalcType(NodeCalcType.REMOVE_NODE);
        return nodeCalc;
    }

    public static ProcessNodeQueueTimeCalc makeLinkList(Long processId) {
        return new ProcessNodeQueueTimeCalc(processId, NodeCalcType.SHOW_LINK_LIST);
    }

    public boolean initNodes(boolean initNode) {
        if (initNode) {
            initLinkQueue(Boolean.FALSE);
            if (CollectionUtil.isEmpty(processNodeList)) {
                return false;
            }
        }

        if (ObjectUtil.isNotNull(processNodeId)) {
            //寻找到当前的节点，这里不从库里面查找，是为了后面的双向绑定
            curCalcNode = findLinkNode(processNodeId);
            if (ObjectUtil.isNull(curCalcNode)) {
                return false;
            }
        }
        defEmptyProcessNode = new BProcessNode(process.getStartTime());
        holidayCfg = JacksonUtil.jsonToList(process.getHolidayCfg(), HolidayType.class);
        log.info("节假日设置#{}", process.getHolidayCfg());
        return true;
    }

    public BProcessNode findLinkNode(Long processNodeId) {
        Optional<BProcessNode> checkNode = processNodeList.stream().filter(item -> processNodeId.equals(item.getId())).findFirst();
        if (Optional.empty().equals(checkNode)) {
            log.info("{}未找到计算节点", messageKey());
            return null;
        }
        return checkNode.get();
    }

    public void initLinkQueue(boolean isShowAccess) {
        processNodeService = SpringUtil.getBean(IBProcessNodeService.class);
        /*获取当前流程的所有可用节点*/
        processNodeList = processNodeService.lambdaQuery().eq(BProcessNode::getProcessId, processId).list();
        processService = SpringUtil.getBean(IBProcessService.class);
        process = processService.getById(processId);
        nodeJoinService = SpringUtil.getBean(IRNodeJoinService.class);
        processJoin = nodeJoinService.lambdaQuery().eq(RNodeJoin::getTarNodeId, processId).eq(RNodeJoin::getJoinType, NodeJoinType.JOIN_PROCESS).one();
        if (CollectionUtil.isEmpty(processNodeList)) {
            log.info("{} 节点队列为空>>>> ,可计算节点数量为0", messageKey());
            processNodeLink = new ProcessNodeLink();
            return;
        }
        //将节点列表转化双向列表
        processNodeLink = ProcessNodeLink.generateNodeLink(Boolean.TRUE, processNodeList, isShowAccess);
    }


    public String messageKey() {
        return String.format("%s#%s", process.getName(), process.getId());
    }

    public String messageKey(BProcessNode processNode) {
        return String.format("%s >> %s", messageKey(), processNode.getName());
    }

    /**
     * 接入状态计算
     *
     * @return
     */
    public void accessCalc() {
        boolean isAccess = CommonUtil.isAccess(calcAccess);
        curCalcNode.setAccessStatus(calcAccess);
        //接入【增加时间】 / 不接入【减少时间】
        this.calcHour = isAccess ? curCalcNode.getWorkDuration() : (-curCalcNode.getWorkDuration());
        log.info("{} 【接入状态】计算工期耗时{}==》》{}", messageKey(curCalcNode), isAccess, calcHour);
        if (!isAccess) {
            curCalcNode.setWorkDuration(0);
        }
        //这里只设置起始时间，后面的会统一计算
        handleAccessNode(isAccess);
        curCalcNode.setWorkDuration(Math.abs(calcHour));
    }


    /**
     * 返回流程节点的更新时间
     *
     * @return
     */
    public ProcessTimeVo lastProcessTime() {
        return new ProcessTimeVo(updateTime, process.getEndTime());
    }

    private ProcessTimeVo calcQueueNode(boolean initNode) {
        log.info("计算类型：[{}], 计算时间：{}", nodeCalcType.getDesc(), calcHour);
        if (nodeCalcType.equals(NodeCalcType.QUEUE_CHANGE_CALC) && calcHour == 0) {
            log.info("队列整体更新，无时间变动无需计算：{}", processId);
            return null;
        }
        boolean initSuccess = initNodes(initNode);
        if (!initSuccess) {
            return new ProcessTimeVo(updateTime, process.getEndTime());
        }
        initSrcData();
        updateTime = LocalDateTime.now().withNano(0);

        switch (nodeCalcType) {
            case ACCESS_CALC: {
                accessCalc();
                break;
            }
            case WORK_TIME_CALC: {
                workTimeCalc();
                calcNodeTime(Boolean.FALSE);
                break;
            }
            case REMOVE_NODE: {
                nodeRemoveCalc();
                calcNodeTime(Boolean.FALSE);
                break;
            }
            case QUEUE_CHANGE_CALC: {
                curCalcNode = processNodeLink.getHead().getProcessNode();
                calcNodeTime(Boolean.TRUE);
                break;
            }
            case QUEUE_END_TIME_CHANGE_CALC: {
                processNodeLink.calcLinkEndTime(CommonUtil.getMaxLocalDateTime(process.getEndTime(), processNodeLink.getTail().getProcessNode().getScheduledEndTime()), holidayCfg);
                processNodeService.updateNodeTimeList(processNodeList);
                return processService.getEndTime(updateTime, processId);
            }
        }

        // 计算完成，往前推最晚结束时间,只有主流程需要计算
//        if (ObjectUtil.isNull(processJoin)) {
            // if(processNodeLink.getTail().getProcessNode().getScheduledEndTime().isAfter(process.getEndTime())){
            //     //不能超过计划结束时间
            //     throw  new InvalidParamException("工期不能超过计划结束时间： "+ LocalDateTimeUtil.formatNormal(process.getEndTime()));
            // }
            // 找最大的时间：
//        processNodeLink.calcLinkEndTime(CommonUtil.getMaxLocalDateTime(process.getEndTime(), processNodeLink.getTail().getProcessNode().getScheduledEndTime()), holidayCfg);
//        }
        processNodeLink.calcLinkEndTime(CommonUtil.getMaxLocalDateTime(process.getEndTime(), processNodeLink.getTail().getProcessNode().getScheduledEndTime()), holidayCfg);
        processNodeService.updateNodeTimeList(processNodeList);
        if (ObjectUtil.isNotNull(processJoin)) {
            process.setEndTime(processNodeLink.getTail().getProcessNode().getScheduledEndTime());
        }
        process.setWorkTotal(processNodeLink.totalWorkDuration());
        // 计算当前流程的总工期
        processService.lambdaUpdate().eq(BProcess::getId, processId)
                .set(BProcess::getWorkTotal, process.getWorkTotal())
                .set(ObjectUtil.isNotNull(processJoin), BProcess::getEndTime, process.getEndTime())
                .set(BProcess::getUpdateTime, updateTime).update();
        calcJoinNode();
        return processService.getEndTime(updateTime, processId);
    }


    public ProcessTimeVo startCalc() {
        return calcQueueNode(Boolean.TRUE);
    }

    public void reCalcTime(Integer calcHour, Long processNodeId) {
        setProcessNodeId(processNodeId);
        setCalcHour(calcHour);
        setNodeCalcType(NodeCalcType.WORK_TIME_CALC);
        calcQueueNode(Boolean.FALSE);
    }

    /**
     * 初始化备份信息，后面方便做对比
     */
    private void initSrcData() {
        srcBProcess = new BProcess();
        srcBProcess.setEndTime(process.getEndTime());
        srcBProcess.setWorkTotal(process.getWorkTotal());

        srcProcessNodeMap = new HashMap<>(processNodeList.size());
        processNodeList.forEach(processNode -> {
            BProcessNode addNode = new BProcessNode();
            addNode.setScheduledStartTime(processNode.getScheduledStartTime());
            addNode.setScheduledEndTime(processNode.getScheduledEndTime());
            addNode.setScheduledLastStartTime(processNode.getScheduledLastStartTime());
            addNode.setScheduledLastEndTime(processNode.getScheduledLastEndTime());
            addNode.setWorkDuration(processNode.getWorkDuration());
            addNode.setId(processNode.getId());
            srcProcessNodeMap.put(processNode.getId(), addNode);
        });
    }

    private void nodeRemoveCalc() {
        // 时间重置
        this.calcHour = -curCalcNode.getWorkDuration();
        curCalcNode.setWorkDuration(0);
        log.info("{} 【节点移除】计算工期耗时{}", messageKey(curCalcNode), calcHour);
    }

    private void workTimeCalc() {
        Integer tempHour = curCalcNode.getWorkDuration();
        curCalcNode.setWorkDuration(calcHour);
        //统一转换为增加时间
        this.calcHour = calcHour - tempHour;
        log.info("{} 【工期调整】计算工期耗时{}== 》》{}", messageKey(curCalcNode), tempHour, calcHour);
    }

    private void calcJoinNode() {
        log.info("{}计算关联节点", messageKey());
        //注意这里一定要避免重复触发的问题
        //节点关联--统一处理
        Map<Long, List<NodeJoinVo>> nodeJoinMap = nodeJoinService.getCalcNodeJoinMap(processId);
        //先看流程是否存在引用(目前只存在子流程)
        List<NodeJoinVo> nodeProcessJoinList = nodeJoinMap.get(processId);
        if (CollectionUtil.isNotEmpty(nodeProcessJoinList)) {
            if (timeChange(srcBProcess.getEndTime(), process.getEndTime())) {
                NodeJoinVo nodeProcessJoin = nodeProcessJoinList.get(0);
                log.info("【{}】###【{}】：", nodeProcessJoin.getJoinName(), nodeProcessJoin.getJoinType().getDesc());
                ProcessNodeQueueTimeCalc.makeCalcHour(process.getWorkTotal(), nodeProcessJoin.getProcessId(), nodeProcessJoin.getNodeId(), true).startCalc();
            }
        }
        //按照节点的先后顺序，统一通知到别的流程
        ProcessNodeInfo cardNodeItem = processNodeLink.getHead();
        while (cardNodeItem != null) {
            BProcessNode cardNode = cardNodeItem.getProcessNode();
            if (ProcessNodeGroupTypeEnum.BRANCH.equals(cardNode.getGroupType())) {
                ProcessNodeInfo groupNodeItem = cardNodeItem.getChildNodeLink().getHead();
                while (groupNodeItem != null) {
                    ProcessNodeInfo groupCarNodeItem = groupNodeItem.getChildNodeLink().getHead();
                    while (groupCarNodeItem != null) {
                        calcJoinNode(nodeJoinMap, groupCarNodeItem.getProcessNode());
                        groupCarNodeItem = groupCarNodeItem.getNextNode();
                    }
                    groupNodeItem = groupNodeItem.getNextNode();
                }
            } else {
                calcJoinNode(nodeJoinMap, cardNode);
            }
            cardNodeItem = cardNodeItem.getNextNode();
        }
    }

    private void calcJoinNode(Map<Long, List<NodeJoinVo>> nodeJoinMap, BProcessNode cardNode) {
        //如果是来源于关联子流程，应该避免重复计算
        if (isFromSubNodeJoin && processNodeId.equals(cardNode.getId())) {
            return;
        }
        List<NodeJoinVo> curNodeJoinList = nodeJoinMap.get(cardNode.getId());
        if (CollectionUtil.isNotEmpty(curNodeJoinList)) {
            BProcessNode srcNode = srcProcessNodeMap.get(cardNode.getId());
            //发生了时间上的改变，需要重置关联方
            boolean changStartTime = timeChange(srcNode.getScheduledStartTime(), cardNode.getScheduledStartTime()),
                    changEndTime = timeChange(srcNode.getScheduledLastEndTime(), cardNode.getScheduledLastEndTime());
            if (changStartTime || changEndTime) {
                Map<NodeJoinType, List<NodeJoinVo>> nodeJoinGroupMap = curNodeJoinList.stream().collect(Collectors.groupingBy(NodeJoinVo::getJoinType));
                List<NodeJoinVo> joinProcessList = nodeJoinGroupMap.get(NodeJoinType.JOIN_PROCESS),
                        nodeJoinList = nodeJoinGroupMap.get(NodeJoinType.NODE_JOIN);
                if (CollectionUtil.isNotEmpty(joinProcessList)) {
                    //1.当前节点存在关联的子流程
                    Long tarProcessId = joinProcessList.get(0).getNodeId();
                    BProcess checkProcess = processService.lambdaQuery().eq(BProcess::getId, tarProcessId).one();
                    log.info("[{}] 当前节点存在【关联的子流程】", messageKey());
                    if (!checkProcess.getStartTime().equals(cardNode.getScheduledStartTime())
                            || !checkProcess.getEndTime().equals(cardNode.getScheduledLastEndTime())) {
                        log.info("[{}] 计算【关联的子流程】", messageKey(srcNode));
                        int timeHour = CommonUtil.calcBetweenHour(cardNode.getScheduledStartTime(), cardNode.getScheduledLastEndTime(), holidayCfg);
                        processService.lambdaUpdate().eq(BProcess::getId, tarProcessId).set(BProcess::getStartTime, cardNode.getScheduledStartTime()).set(BProcess::getEndTime, cardNode.getScheduledLastEndTime()).update();
                        ProcessNodeQueueTimeCalc.makeQueueChange(timeHour, tarProcessId).startCalc();
                    }
                    return;
                }
                if (CollectionUtil.isNotEmpty(nodeJoinList)) {
                    //3.当前节点被其他节点关联了
                    Map<Long, List<NodeJoinVo>> processGroupMap = nodeJoinList.stream().collect(Collectors.groupingBy(NodeJoinVo::getNodeId));
                    log.info("被关联多流程ID=》{}", processGroupMap.keySet());
                    Map<Long, BProcessNode> processNodeMap = processNodeService.lambdaQuery().in(BProcessNode::getId, processGroupMap.keySet())
                            .list().stream().collect(Collectors.toMap(BProcessNode::getId, Function.identity()));
                    processGroupMap.keySet().forEach((processNodeId) -> {
                        nodeJoinService.calcNodeJoinInfo(processNodeMap.get(processNodeId), Boolean.TRUE);
                    });
                }
            }
        }
    }

    private boolean timeChange(LocalDateTime time1, LocalDateTime time2) {
        return !time1.equals(time2);
    }

    /**
     * 根据接入状态设置计划开始和计划结束时间
     *
     * @return
     */
    private void handleAccessNode(boolean isAccess) {
        ProcessNodeInfo preNode = curCalcNode.getNodeInfo().getPreNode();
        if (isAccess) {
            // 【不接入】 转换为【接入】,找前置节点
            //操作的情景，有下面几种
            // 1. 主分支节点 2.分组类的节点（必有一个可用节点保障组可用）
            // 情景 2 处理
            if (ObjectUtil.isNull(preNode)) {
                //前置节点为空，用组或者空节点,赋值计划开始时间，然后根据工期计算计划时间
                BProcessNode handleNode = curCalcNode.isMainNode() ? defEmptyProcessNode : curCalcNode.getNodeInfo().getNodeLink().getParentNode().getProcessNode();
                curCalcNode.setScheduledStartTime(handleNode.getScheduledStartTime());
            } else {
                BProcessNode handleNode = preNode.getProcessNode();
                //找到前置节点，前置节点先设置最晚时间信息
                handleNode.setScheduledLastStartTime(handleNode.getScheduledStartTime());
                handleNode.setScheduledLastEndTime(handleNode.getScheduledEndTime());
                curCalcNode.setScheduledStartTime(handleNode.getScheduledEndTime());
            }
        } else {
            //【接入】 转换为【不接入】,前后节点串联
            ProcessNodeInfo nextNode = curCalcNode.getNodeInfo().getNextNode();
            if (ObjectUtil.isNotNull(nextNode)) {
                nextNode.setPreNode(preNode);
                if (ObjectUtil.isNotNull(preNode)) {
                    preNode.setNextNode(nextNode);
                } else {
                    curCalcNode.getNodeInfo().getNodeLink().setHead(nextNode);
                }
            } else if (ObjectUtil.isNotNull(preNode)) {
                preNode.setNextNode(null);
            }
        }
        calcNodeTime(Boolean.FALSE, Boolean.FALSE);
    }


    private void calcNodeTime(boolean calcStartTime) {
        calcNodeTime(calcStartTime, Boolean.FALSE);
    }

    private void calcNodeTime(boolean calcStartTime, boolean skipCurNode) {
        // 修改分支上的卡片
        if (!curCalcNode.isMainNode()) {
            // 额外计算整个分支
            curCalcNode.getNodeInfo().getNodeLink().getParentNode().getNodeLink().getParentNode().calcCurBreachNodeTime(Boolean.TRUE, curCalcNode.getNodeInfo(), calcHour, holidayCfg);
        } else if (curCalcNode.getGroupType().equals(ProcessNodeGroupTypeEnum.BRANCH)) {
            // 分支时间变更
            curCalcNode.getNodeInfo().calcBreachNodeTime(holidayCfg, calcHour);
        } else {
            // 普通卡片
            curCalcNode.getNodeInfo().calcLinkNodeTime(holidayCfg, calcHour, calcStartTime, skipCurNode);
        }
    }

}
