package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.bo.ProcessNodeQueueTimeCalc;
import com.wfms.bo.node.JoinTimeInfo;
import com.wfms.dao.mapper.RNodeJoinMapper;
import com.wfms.entity.BProcess;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.RNodeJoin;
import com.wfms.enums.HolidayType;
import com.wfms.service.IBProcessNodeService;
import com.wfms.service.IBProcessService;
import com.wfms.service.IRNodeJoinService;
import com.wfms.util.CommonUtil;
import com.wfms.util.JacksonUtil;
import com.wfms.vo.process.NodeJoinVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-07-02
 */
@Service
@Slf4j
public class RNodeJoinServiceImpl extends ServiceImpl<RNodeJoinMapper, RNodeJoin> implements IRNodeJoinService {

    @Autowired
    private RNodeJoinMapper nodeJoinMapper;

    @Lazy
    @Autowired
    private IBProcessService processService;

    @Lazy
    @Autowired
    private IBProcessNodeService processNodeService;

    @Override
    public Map<Long, List<NodeJoinVo>> getNodeJoinMap(Long processId) {
        List<NodeJoinVo> processNodeList = nodeJoinMapper.getNodeJoinInfo(processId);
        if (CollectionUtil.isNotEmpty(processNodeList)) {
            return processNodeList.stream().collect(Collectors.groupingBy(NodeJoinVo::getNodeId));
        }
        return new HashMap<>();
    }

    @Override
    public void calcNodeJoinInfo(BProcessNode calcNode, boolean isAdd) {
        List<BProcessNode> processNodesList = nodeJoinMapper.queryNodeJoinInfo(calcNode.getId());
        JoinTimeInfo joinTimeInfo = JacksonUtil.parseObject(calcNode.getJoinTimeInfo(), JoinTimeInfo.class);
        if (!isAdd && CollectionUtil.isEmpty(processNodesList)) {
            //无关联，时间重置
            processNodeService.lambdaUpdate().eq(BProcessNode::getId, calcNode.getId())
                    .set(BProcessNode::getScheduledStartTime, joinTimeInfo.getCacheTime())
                    .set(BProcessNode::getJoinTimeInfo, null)
                    .update();
            ProcessNodeQueueTimeCalc.makeCalcHour(0, calcNode).startCalc();
        } else if (CollectionUtil.isNotEmpty(processNodesList)) {
            LocalDateTime startTime = processNodesList.stream().map(BProcessNode::getScheduledStartTime).sorted().findFirst().get(), endTime = processNodesList.stream().map(BProcessNode::getScheduledEndTime).sorted(Comparator.reverseOrder()).findFirst().get();
            LocalDateTime minStartTime = calcNode.getScheduledStartTime(), maxEndTime = endTime;
            if (ObjectUtil.isNull(joinTimeInfo)) {
                joinTimeInfo = new JoinTimeInfo(startTime, endTime, calcNode.getScheduledStartTime());
                calcNode.setWorkDuration(0);
            } else {
                joinTimeInfo.setStartTime(startTime);
                joinTimeInfo.setEndTime(endTime);
            }
            boolean isBeforeTimeNode = false;
            //取时间最大包络
            if (calcNode.getScheduledStartTime().isAfter(endTime)) {
                //如：当前时间是6.2-6.3，关联的时间点为2.8-2.10，哪么这个节点的时间就应该为2.8-2.10
                if (calcNode.getScheduledStartTime().isAfter(startTime)) {
                    isBeforeTimeNode = true;
                    minStartTime = startTime;
                }
            } else {
                if (calcNode.getScheduledStartTime().isAfter(startTime)) {
                    //如：当前时间是6.2-6.3，关联的时间点为6.8-9.10，这个节点的时间就应该为6.2-9.10
                    maxEndTime = calcNode.getScheduledStartTime();
                } else {
                    //如：当前时间是2.2-6.3，关联的时间点为6.8-9.10，这个节点的时间就应该为2.2-9.10
                    minStartTime = calcNode.getScheduledStartTime();
                }
            }
            String timeInfoJson = joinTimeInfo.toJson();
            log.info("计算【{}】关联时间点:{}", calcNode.getName(), timeInfoJson);
            if (isBeforeTimeNode) {
                processNodeService.lambdaUpdate().eq(BProcessNode::getId, calcNode.getId())
                        .set(BProcessNode::getJoinTimeInfo, timeInfoJson)
                        .set(BProcessNode::getScheduledStartTime, minStartTime)
                        .set(BProcessNode::getScheduledEndTime, maxEndTime)
                        .update();
                ProcessNodeQueueTimeCalc.makeCalcHour(0, calcNode).startCalc();
            } else {
                processNodeService.lambdaUpdate().eq(BProcessNode::getId, calcNode.getId()).set(BProcessNode::getJoinTimeInfo, timeInfoJson).update();
                BProcess process = processService.getById(calcNode.getProcessId());
                List<HolidayType> holidayCfg = JacksonUtil.jsonToList(process.getHolidayCfg(), HolidayType.class);
                int startBetHour = CommonUtil.calcBetweenHour(calcNode.getScheduledStartTime(), maxEndTime, holidayCfg);
                ProcessNodeQueueTimeCalc.makeCalcHour(startBetHour, calcNode).startCalc();
            }
        }
    }

    @Override
    public boolean canJoinNode(Long nodeId, Long joinNodeId) {
        return nodeJoinMapper.joinNodeCount(nodeId, joinNodeId) < 1;
    }

    @Override
    public boolean canMoveNode(Long nodeId) {
        return nodeJoinMapper.canMoveNode(nodeId) < 1;
    }

    @Override
    public Map<Long, List<NodeJoinVo>> getCalcNodeJoinMap(Long processId) {
        List<NodeJoinVo> processNodeList = nodeJoinMapper.getCalcNodeJoinList(processId);
        if (CollectionUtil.isNotEmpty(processNodeList)) {
            return processNodeList.stream().collect(Collectors.groupingBy(NodeJoinVo::getTarNodeId));
        }
        return new HashMap<>();
    }

    @Override
    public List<Long> getSubProcessId(List<Long> processIdList) {
        return nodeJoinMapper.getSubProcessId(processIdList);
    }
}
