package com.sf.form.utils;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.form.model.dto.BWaveProcessSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.entity.BWaveProcess;
import com.sf.form.model.entity.BWaveProcessNode;
import com.sf.form.model.enums.ApplyTypeEnum;
import com.sf.form.model.enums.DingTalkActTypeEnum;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 钉钉流程转换器
 * 将前端筛选过的节点转换为流程和节点数据
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DingTalkProcessConverter {

    /**
     * 转换流程数据
     *
     * @param submitDTO 流程提交数据
     * @return 流程实体
     */
    public BWaveProcess convertToProcess(BWaveProcessSubmitDTO submitDTO) {
        if (submitDTO == null) {
            throw new InvalidParamException("流程提交数据不能为空");
        }

        BWaveProcess process = new BWaveProcess();
        // 如果外面传进来的自定义流程id不为空，则使用外面传进来的ID，否则生成雪花ID
        process.setId(Objects.nonNull(submitDTO.getCustomProcessId()) ? submitDTO.getCustomProcessId() : IdUtil.getSnowflakeNextId());
        process.setSystemId(submitDTO.getSystemId());
        process.setProcessVersionId(submitDTO.getProcessVersionId());
        process.setTitle(submitDTO.getTitle());
        process.setProcessStatus(SfProcessStatusEnum.IN_PROGRESS); // 0-待处理
        process.setHandleSequence(1); // 初始处理第一个节点
        process.setRefInfo(submitDTO.getRefInfo());
        process.setCardData(submitDTO.getCardData());
        process.setCreateAt(LocalDateTime.now());
        process.setUpdateAt(LocalDateTime.now());
        process.setRefId(submitDTO.getRefId());
        process.setBusType(submitDTO.getBusType());
        process.setBusId(submitDTO.getBusId());
        process.setSubmitNodeLinkInfo(JacksonUtil.toJsonString(submitDTO.getProcessNodeConfigList()));
        return process;
    }

    /**
     * 转换流程节点数据
     * 将包含route和condition的复杂结构转换为线性结构
     * 移除route和condition节点，调整prevId连接关系
     *
     * @param processId 流程ID
     * @param nodeList 节点列表
     * @return 节点实体列表
     */
    public List<BWaveProcessNode> convertToProcessNodes(Long processId, List<DingTalkProcessNodeSubmitDTO> nodeList) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }
        if (nodeList == null || nodeList.isEmpty()) {
            throw new InvalidParamException("节点列表不能为空");
        }

        // 1. 用nodeId做KEY映射MAP
        Map<String, DingTalkProcessNodeSubmitDTO> nodeMap = new HashMap<>();
        for (DingTalkProcessNodeSubmitDTO node : nodeList) {
            if (!StringUtils.hasText(node.getNodeId())) {
                throw new InvalidParamException("节点ID不能为空");
            }
            nodeMap.put(node.getNodeId(), node);
        }

        // 2. 根据nodeId生成雪花ID的MAP
        Map<String, Long> nodeIdToSnowflakeIdMap = new HashMap<>();
        for (String nodeId : nodeMap.keySet()) {
            nodeIdToSnowflakeIdMap.put(nodeId, IdUtil.getSnowflakeNextId());
        }

        // 3. 线性化转换：移除route和condition节点，调整连接关系
        List<DingTalkProcessNodeSubmitDTO> linearNodes = convertToLinearStructure(nodeList, nodeMap);

        // 4. 生成b_wave_process_node的数据
        List<BWaveProcessNode> processNodes = new ArrayList<>();
        int sequence = 1;

        // 按顺序处理线性化后的节点
        for (int i = 0; i < linearNodes.size(); i++) {
            DingTalkProcessNodeSubmitDTO node = linearNodes.get(i);
            
            // 计算下一个节点ID
            String nextNodeId = calculateNextNodeId(linearNodes, i);
            
            List<BWaveProcessNode> nodeRecords = generateNodeRecords(processId, node, sequence, nodeIdToSnowflakeIdMap, nextNodeId);
            processNodes.addAll(nodeRecords);
            sequence++;
        }

        return processNodes;
    }

    /**
     * 将包含route和condition的复杂结构转换为线性结构
     * 移除route和condition节点，调整prevId连接关系
     * 
     * @param nodeList 原始节点列表
     * @param nodeMap 节点映射
     * @return 线性化后的节点列表
     */
    private List<DingTalkProcessNodeSubmitDTO> convertToLinearStructure(List<DingTalkProcessNodeSubmitDTO> nodeList, 
                                                                       Map<String, DingTalkProcessNodeSubmitDTO> nodeMap) {
        List<DingTalkProcessNodeSubmitDTO> linearNodes = new ArrayList<>();
        
        // 按原始顺序处理节点
        for (DingTalkProcessNodeSubmitDTO node : nodeList) {
            if (DingTalkNodeTypeEnum.ROUTE.equals(node.getType())) {
                // route节点：跳过，但需要处理其分支
                String routePrevId = node.getPrevId();
                String routeNodeId = node.getNodeId();

                // 找到condition节点
                Optional<DingTalkProcessNodeSubmitDTO> conditionNodeOption = nodeList.stream().filter(otherNode -> Objects.nonNull(otherNode.getPrevId()) && otherNode.getPrevId().equals(routeNodeId) && DingTalkNodeTypeEnum.CONDITION.equals(otherNode.getType())).findFirst();
                if(!conditionNodeOption.isPresent()){
                    throw new InvalidParamException("结构传递错误！");
                }
                DingTalkProcessNodeSubmitDTO conditionNode = conditionNodeOption.get();
                // 找到condition节点后面的第一个节点
                Optional<DingTalkProcessNodeSubmitDTO> firstNodeOption = nodeList.stream()
                        .filter(otherNode -> Objects.nonNull(otherNode.getPrevId()) && otherNode.getPrevId().equals(conditionNode.getNodeId()) &&
                                !DingTalkNodeTypeEnum.CONDITION.equals(otherNode.getType()) &&
                                !DingTalkNodeTypeEnum.ROUTE.equals(otherNode.getType())).findFirst();
                if(!firstNodeOption.isPresent()){
                    throw new InvalidParamException("firstNode结构传递错误！");
                }
                DingTalkProcessNodeSubmitDTO firstNode = firstNodeOption.get();

                String firstNodeCondition = firstNode.getCondition();
                if(StrUtil.isBlank(firstNodeCondition)){
                    throw new InvalidParamException("条件分支中第一个节点的condition条件不能为空！");
                }
                firstNode.setPrevId(routePrevId);
                // 找到当前ROUTE后面的condition后面的节点的最后一个节点
                DingTalkProcessNodeSubmitDTO newfirstNode = copyNode(firstNode);
                newfirstNode.setPrevId(routePrevId);
                linearNodes.add(newfirstNode);
                String firstNodeId = firstNode.getNodeId();
                boolean foundMoreNodes = true;

                String lastNodeId = firstNodeId;
                while (foundMoreNodes) {
                    foundMoreNodes = false;
                    for (DingTalkProcessNodeSubmitDTO nodeIn : nodeList) {
                        // 跳过已经处理过的节点和特殊节点
                        if (DingTalkNodeTypeEnum.CONDITION.equals(nodeIn.getType()) ||
                                DingTalkNodeTypeEnum.ROUTE.equals(nodeIn.getType())) {
                            continue;
                        }
                        // 找到prevId等于当前lastNodeId的节点
                        if (Objects.nonNull(nodeIn.getPrevId()) && nodeIn.getPrevId().equals(lastNodeId)) {

                             // 检查是否已经被处理过
                            boolean alreadyProcessed = linearNodes.stream()
                            .anyMatch(processedNode -> processedNode.getNodeId().equals(nodeIn.getNodeId()));

                            if (!alreadyProcessed) {
                                DingTalkProcessNodeSubmitDTO newNodeIn = copyNode(nodeIn);
                                linearNodes.add(newNodeIn); // 添加找到的节点
                                lastNodeId = nodeIn.getNodeId();
                                foundMoreNodes = true;
                                break;
                            }
                        }
                    }
                }
                Optional<DingTalkProcessNodeSubmitDTO> afterFirstNodeOption = nodeList.stream()
                        .filter(otherNode -> Objects.nonNull(otherNode.getPrevId()) && otherNode.getPrevId().equals(routeNodeId) &&
                        !DingTalkNodeTypeEnum.CONDITION.equals(otherNode.getType()) &&
                        !DingTalkNodeTypeEnum.ROUTE.equals(otherNode.getType())).findFirst();
                if(afterFirstNodeOption.isPresent()){
                    DingTalkProcessNodeSubmitDTO afterFirstNode = afterFirstNodeOption.get();
                    DingTalkProcessNodeSubmitDTO newAfterFirstNode = copyNode(afterFirstNode);
                    newAfterFirstNode.setPrevId(lastNodeId);
                    linearNodes.add(newAfterFirstNode);
                }
            } else if (DingTalkNodeTypeEnum.CONDITION.equals(node.getType())) {
                // condition节点：跳过，在route处理中已经处理了其子节点
                continue;
            } else {
              /*  // 其他节点：检查是否已经被route处理过
                boolean processedByRoute = false;
                for (DingTalkProcessNodeSubmitDTO prevNode : nodeList) {
                    if (DingTalkNodeTypeEnum.ROUTE.equals(prevNode.getType()) &&
                        prevNode.getNodeId().equals(node.getPrevId())) {
                        processedByRoute = true;
                        break;
                    }
                }

                if (!processedByRoute) {
                    // 没有被route处理过，直接添加
                    linearNodes.add(copyNode(node));
                }*/
                // 检查是否已经被处理过
                boolean alreadyProcessed = linearNodes.stream()
                        .anyMatch(processedNode -> processedNode.getNodeId().equals(node.getNodeId()));
                if (!alreadyProcessed) {
                    // 没有被处理过，直接添加
                    linearNodes.add(copyNode(node));
                }
            }
        }
        
        return linearNodes;
    }
    
    /**
     * 复制节点对象
     * 
     * @param source 源节点
     * @return 复制的节点
     */
    private DingTalkProcessNodeSubmitDTO copyNode(DingTalkProcessNodeSubmitDTO source) {
        DingTalkProcessNodeSubmitDTO copy = new DingTalkProcessNodeSubmitDTO();
        copy.setNodeId(source.getNodeId());
        copy.setType(source.getType());
        copy.setName(source.getName());
        copy.setPrevId(source.getPrevId());
        copy.setCondition(source.getCondition());
        copy.setProperties(source.getProperties());
        return copy;
    }

    /**
     * 计算下一个节点ID
     * 线性化后的节点列表直接按顺序计算
     *
     * @param linearNodes 线性化后的节点列表
     * @param currentIndex 当前节点索引
     * @return 下一个节点ID，如果没有下一个节点则返回null
     */
    private String calculateNextNodeId(List<DingTalkProcessNodeSubmitDTO> linearNodes, int currentIndex) {
        if (currentIndex + 1 < linearNodes.size()) {
            return linearNodes.get(currentIndex + 1).getNodeId();
        }
        return null;
    }
    

    /**
     * 根据节点类型和actType生成节点记录
     * 如果是与签或或签，会为每个用户生成一个节点记录
     * 如果是依次审批或抄送节点，只生成一个节点记录
     *
     * @param processId 流程ID
     * @param node 节点
     * @param sequence 序号
     * @param nodeIdToSnowflakeIdMap 节点ID到雪花ID的映射
     * @param nextNodeId 下一个节点ID
     * @return 节点记录列表
     */
    private List<BWaveProcessNode> generateNodeRecords(Long processId, DingTalkProcessNodeSubmitDTO node, 
                                                      int sequence, Map<String, Long> nodeIdToSnowflakeIdMap, String nextNodeId) {
        List<BWaveProcessNode> nodeRecords = new ArrayList<>();
        
        // 获取审批方式类型
        SfNodeApplyEnum applyType = determineApplyType(node);
        
        // 获取用户列表
        List<String> userList = getUserList(node);
        
        if (userList == null || userList.isEmpty()) {
            // 没有用户列表，生成一个空用户ID的记录
            BWaveProcessNode processNode = createProcessNode(processId, node, sequence, nodeIdToSnowflakeIdMap, applyType, null, nextNodeId);
            nodeRecords.add(processNode);
        } else if (SfNodeApplyEnum.AND_APPLY.equals(applyType) || SfNodeApplyEnum.OR_APPLY.equals(applyType) || SfNodeApplyEnum.CC.equals(applyType)) {
            // 与签或或签：为每个用户生成一个节点记录，使用相同的sequence
            for (String userIdStr : userList) {
                try {
                    Long userId = Long.parseLong(userIdStr);
                    BWaveProcessNode processNode = createProcessNode(processId, node, sequence, nodeIdToSnowflakeIdMap, applyType, userId, nextNodeId);
                    nodeRecords.add(processNode);
                } catch (NumberFormatException e) {
                    log.warn("用户ID格式错误，节点ID：{}，用户ID：{}", node.getNodeId(), userIdStr);
                }
            }
        } else {
            // 依次审批或抄送节点：只生成一个节点记录，取第一个用户ID
            /*Long userId = null;
            try {
                userId = Long.parseLong(userList.get(0));
            } catch (NumberFormatException e) {
                log.warn("用户ID格式错误，节点ID：{}，用户ID：{}", node.getNodeId(), userList.get(0));
            }
            BWaveProcessNode processNode = createProcessNode(processId, node, sequence, nodeIdToSnowflakeIdMap, applyType, userId, nextNodeId);
            nodeRecords.add(processNode);*/
            throw new InvalidParamException("节点传参有误，暂不支持此操作");
        }
        
        return nodeRecords;
    }

    /**
     * 确定审批方式类型
     *
     * @param node 节点
     * @return 审批方式类型
     */
    private SfNodeApplyEnum determineApplyType(DingTalkProcessNodeSubmitDTO node) {
        // 抄送节点
        if (DingTalkNodeTypeEnum.NOTIFIER.equals(node.getType())) {
            return SfNodeApplyEnum.CC;
        }
        
        // 开始节点默认为依次审批
        if (DingTalkNodeTypeEnum.START.equals(node.getType())) {
            return SfNodeApplyEnum.AND_APPLY;
        }
        
        // 审批节点根据actType判断
        if (DingTalkNodeTypeEnum.APPROVER.equals(node.getType()) && node.getProperties() != null) {
            DingTalkActTypeEnum actType = node.getProperties().getActType();
            if (actType == null) {
                // actType为null，默认为依次审批
                return SfNodeApplyEnum.AND_APPLY;
            }
            
            switch (actType) {
                // 如果前端不传默认就是会签
                case AND:
                default:
                    return SfNodeApplyEnum.AND_APPLY;
                case OR:
                    return SfNodeApplyEnum.OR_APPLY;
            }
        }
        
        // 默认会签
        return SfNodeApplyEnum.AND_APPLY;
    }

    /**
     * 获取用户列表
     *
     * @param node 节点
     * @return 用户列表
     */
    private List<String> getUserList(DingTalkProcessNodeSubmitDTO node) {
        if (node.getProperties() != null && node.getProperties().getUserList() != null) {
            return node.getProperties().getUserList();
        }
        return null;
    }

    /**
     * 创建流程节点记录
     *
     * @param processId 流程ID
     * @param node 节点
     * @param sequence 序号
     * @param nodeIdToSnowflakeIdMap 节点ID到雪花ID的映射
     * @param applyType 审批方式类型
     * @param userId 用户ID
     * @param nextNodeId 下一个节点ID
     * @return 流程节点记录
     */
    private BWaveProcessNode createProcessNode(Long processId, DingTalkProcessNodeSubmitDTO node, 
                                             int sequence, Map<String, Long> nodeIdToSnowflakeIdMap,
                                               SfNodeApplyEnum applyType, Long userId, String nextNodeId) {
        BWaveProcessNode processNode = new BWaveProcessNode();
        processNode.setId(IdUtil.getSnowflakeNextId()); // 为每个记录生成新的ID
        processNode.setProcessId(processId);
        processNode.setSequence(sequence);
        processNode.setCacheNodeId(node.getNodeId());
        processNode.setCacheNextNodeId(nextNodeId);
        processNode.setUserId(userId);
        processNode.setCondition(node.getCondition());
        processNode.setApprovalType(node.getType());
        processNode.setApprovalStatus(SfProcessStatusEnum.UN_START); // 0-待审批
        processNode.setApplyType(applyType);
        processNode.setCreateAt(LocalDateTime.now());
        processNode.setNodeName(node.getName());
        return processNode;
    }



}

