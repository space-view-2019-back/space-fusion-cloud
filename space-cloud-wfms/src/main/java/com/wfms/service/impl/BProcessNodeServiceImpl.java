package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.BProcessNodeMapper;
import com.wfms.dto.node.QueryNodePageDTO;
import com.wfms.entity.BProcess;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.RNodeJoin;
import com.wfms.enums.NodeJoinType;
import com.wfms.enums.ProcessNodeGroupTypeEnum;
import com.wfms.enums.ProcessNodeTypeEnum;
import com.wfms.service.IBProcessNodeService;
import com.wfms.service.IBProcessService;
import com.wfms.service.IRNodeJoinService;
import com.wfms.util.CommonUtil;
import com.wfms.vo.process.ProcessNodeNameVo;
import com.wfms.vo.work.UserUnWriteWorkRecordVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
@Service
public class BProcessNodeServiceImpl extends ServiceImpl<BProcessNodeMapper, BProcessNode> implements IBProcessNodeService {

    @Autowired
    private BProcessNodeMapper processNodeMapper;

    @Autowired
    private IRNodeJoinService nodeJoinService;

    @Lazy
    @Autowired
    private IBProcessService processService;


    @Override
    public List<UserUnWriteWorkRecordVO> unWriteWorkRecordUser(LocalDate workDate) {
        return processNodeMapper.unWriteWorkRecordUser(workDate);
    }

    @Override
    public Set<Long> assignUserNodes(Long userId, LocalDate queryDate) {
        return processNodeMapper.assignUserNodes(userId, queryDate);
    }

    @Override
    public Map<Long, List<ProcessNodeNameVo>> getProcessNodeInfoGroup(Set<Long> queryIds) {
        List<ProcessNodeNameVo> processNodeInfoList = getProcessNodeInfo(queryIds);
        // 如果当前节点的流程被关联，则填充上级节点信息
        makeParentNodeInfo(processNodeInfoList);
        return processNodeInfoList.stream().collect(Collectors.groupingBy(ProcessNodeNameVo::getStyleId));
    }

    /**
     * 如果当前节点的流程被关联，则填充上级节点信息
     * @param processNodeInfoList
     */
    private void makeParentNodeInfo(List<ProcessNodeNameVo> processNodeInfoList) {
        if(CollectionUtil.isNotEmpty(processNodeInfoList)){
            // 单独查一下父节点信息
            List<RNodeJoin> rNodeJoinList = nodeJoinService.lambdaQuery().in(RNodeJoin::getTarNodeId, processNodeInfoList.stream().map(ProcessNodeNameVo::getProcessId).collect(Collectors.toSet())).eq(RNodeJoin::getJoinType, NodeJoinType.JOIN_PROCESS).list();
            if(CollectionUtil.isNotEmpty(rNodeJoinList)){
                // rNodeJoinList转换成tar_node_id对应RNodeJoin的map
                Map<Long, RNodeJoin> rNodeJoinMap = rNodeJoinList.stream().collect(Collectors.toMap(RNodeJoin::getTarNodeId, item -> item));
                // 查询父节点信息
                Set<Long> parentNodeId = rNodeJoinList.stream().map(RNodeJoin::getNodeId).collect(Collectors.toSet());
                List<BProcessNode> bProcessNodeList = this.lambdaQuery().in(BProcessNode::getId, parentNodeId).list();
                // 转换成id Map
                Map<Long, BProcessNode> parentNodeMap = bProcessNodeList.stream().collect(Collectors.toMap(BProcessNode::getId, item -> item));
                // 查询父流程信息
                Set<Long> parentProcessId = rNodeJoinList.stream().map(RNodeJoin::getProcessId).collect(Collectors.toSet());
                List<BProcess> bProcessList = processService.lambdaQuery().in(BProcess::getId, parentProcessId).list();
                // 转换成id Map
                Map<Long, BProcess> parentProcessMap = bProcessList.stream().collect(Collectors.toMap(BProcess::getId, item -> item));
                processNodeInfoList.forEach(item -> {
                    // parentNodeId赋值，判断非空
                    item.setParentNodeId(rNodeJoinMap.get(item.getProcessId()) == null ? null : rNodeJoinMap.get(item.getProcessId()).getNodeId());
                    item.setParentProcessId(rNodeJoinMap.get(item.getProcessId()) == null ? null : rNodeJoinMap.get(item.getProcessId()).getProcessId());
                    // 父节点名称赋值，父节点流程名称赋值，判断非空
                    if (item.getParentNodeId() != null) {
                        item.setParentNodeName(parentNodeMap.get(item.getParentNodeId()) == null ? null : parentNodeMap.get(item.getParentNodeId()).getName());
                        item.setParentProcessName(parentProcessMap.get(item.getParentProcessId()) == null ? null : parentProcessMap.get(item.getParentProcessId()).getName());
                    }
                });
            }
        }
    }

    @Override
    public Map<Long, String> getProcessNodeInfoMap(Set<Long> queryIds) {
        return getProcessNodeInfo(queryIds).stream().collect(Collectors.toMap(ProcessNodeNameVo::getNodeId, ProcessNodeNameVo::calcName));
    }

    @Override
    public void updateNodeTimeList(List<BProcessNode> updateList) {
        processNodeMapper.updateNodeTimeList(updateList);
    }


    @Override
    public void updateNodeJoinInfo(List<BProcessNode> updateList) {
        processNodeMapper.updateNodeJoinInfo(updateList);
    }

    @Override
    public void updateByRemoveBranch(List<BProcessNode> nodeList) {
        processNodeMapper.updateByRemoveBranch(nodeList);
    }

    @Override
    public void updateMoveNodeInfo(List<BProcessNode> updateNodeList) {
        processNodeMapper.updateMoveNodeInfo(updateNodeList);
    }

    @Override
    public List<BProcessNode> getShowWbsNode(List<Long> subProcessList) {
        return lambdaQuery().in(BProcessNode::getProcessId, subProcessList)
                .eq(BProcessNode::getAccessStatus, CommonUtil.ACCESS_CODE)
                .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD)
                .ne(BProcessNode::getNodeType, ProcessNodeTypeEnum.MILEPOST)
                .list();
    }

    @Override
    public Page<BProcessNode> listPage(QueryNodePageDTO pageDTO) {
        return processNodeMapper.listPage(pageDTO);
    }

    private List<ProcessNodeNameVo> getProcessNodeInfo(Set<Long> queryIds) {
        if (CollectionUtil.isEmpty(queryIds)) {
            return new ArrayList<>();
        }
        List<ProcessNodeNameVo> nodeNameVoList = processNodeMapper.getProcessNodeInfo(queryIds);
        nodeNameVoList.forEach(item -> {
            item.splitProcessInfo();
        });
        return nodeNameVoList;
    }


}
