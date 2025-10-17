package com.sf.form.utils;

import cn.hutool.core.util.IdUtil;
import com.sf.core.exception.InvalidParamException;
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
        process.setId(IdUtil.getSnowflakeNextId());
        process.setSystemId(submitDTO.getSystemId());
        process.setProcessVersionId(submitDTO.getProcessVersionId());
        process.setTitle(submitDTO.getTitle());
        process.setProcessStatus(0); // 0-待处理
        process.setHandleSequence(1); // 初始处理第一个节点
        process.setRefInfo(submitDTO.getRefInfo());
        process.setCardData(submitDTO.getCardData());
        process.setCreateAt(LocalDateTime.now());
        process.setUpdateAt(LocalDateTime.now());
        process.setRefId(submitDTO.getRefId());
        process.setBusType(submitDTO.getBusType());
        process.setBusId(submitDTO.getBusId());

        return process;
    }

    /**
     * 转换流程节点数据
     * 根据actType判断当前节点是与签还是或签还是依次，从节点里面拿出来的用户id，判断actType是null则是默认的依次审批
     * 支持用户自由配置的任意节点顺序和组合，动态分析节点执行顺序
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

        // 3. 动态分析节点执行顺序，支持任意节点组合
        List<DingTalkProcessNodeSubmitDTO> orderedNodes = analyzeNodeExecutionOrder(nodeList, nodeMap);

        // 4. 生成b_wave_process_node的数据
        List<BWaveProcessNode> processNodes = new ArrayList<>();
        int sequence = 1;

        // 按执行顺序处理所有节点
        for (DingTalkProcessNodeSubmitDTO node : orderedNodes) {
            // 跳过route和condition节点，它们不直接存储到数据库
            if (DingTalkNodeTypeEnum.ROUTE.equals(node.getType()) || 
                DingTalkNodeTypeEnum.CONDITION.equals(node.getType())) {
                continue;
            }
            
            List<BWaveProcessNode> nodeRecords = generateNodeRecords(processId, node, sequence, nodeIdToSnowflakeIdMap);
            processNodes.addAll(nodeRecords);
            sequence++;
        }

        return processNodes;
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
     * @return 节点记录列表
     */
    private List<BWaveProcessNode> generateNodeRecords(Long processId, DingTalkProcessNodeSubmitDTO node, 
                                                      int sequence, Map<String, Long> nodeIdToSnowflakeIdMap) {
        List<BWaveProcessNode> nodeRecords = new ArrayList<>();
        
        // 获取审批方式类型
        ApplyTypeEnum applyType = determineApplyType(node);
        
        // 获取用户列表
        List<String> userList = getUserList(node);
        
        if (userList == null || userList.isEmpty()) {
            // 没有用户列表，生成一个空用户ID的记录
            BWaveProcessNode processNode = createProcessNode(processId, node, sequence, nodeIdToSnowflakeIdMap, applyType, null);
            nodeRecords.add(processNode);
        } else if (ApplyTypeEnum.AND_APPLY.equals(applyType) || ApplyTypeEnum.OR_APPLY.equals(applyType)) {
            // 与签或或签：为每个用户生成一个节点记录，使用相同的sequence
            for (String userIdStr : userList) {
                try {
                    Long userId = Long.parseLong(userIdStr);
                    BWaveProcessNode processNode = createProcessNode(processId, node, sequence, nodeIdToSnowflakeIdMap, applyType, userId);
                    nodeRecords.add(processNode);
                } catch (NumberFormatException e) {
                    log.warn("用户ID格式错误，节点ID：{}，用户ID：{}", node.getNodeId(), userIdStr);
                }
            }
        } else {
            // 依次审批或抄送节点：只生成一个节点记录，取第一个用户ID
            Long userId = null;
            try {
                userId = Long.parseLong(userList.get(0));
            } catch (NumberFormatException e) {
                log.warn("用户ID格式错误，节点ID：{}，用户ID：{}", node.getNodeId(), userList.get(0));
            }
            BWaveProcessNode processNode = createProcessNode(processId, node, sequence, nodeIdToSnowflakeIdMap, applyType, userId);
            nodeRecords.add(processNode);
        }
        
        return nodeRecords;
    }

    /**
     * 确定审批方式类型
     *
     * @param node 节点
     * @return 审批方式类型
     */
    private ApplyTypeEnum determineApplyType(DingTalkProcessNodeSubmitDTO node) {
        // 抄送节点
        if (DingTalkNodeTypeEnum.NOTIFIER.equals(node.getType())) {
            return ApplyTypeEnum.NOTIFIER;
        }
        
        // 开始节点默认为依次审批
        if (DingTalkNodeTypeEnum.START.equals(node.getType())) {
            return ApplyTypeEnum.SEQUENTIAL_APPLY;
        }
        
        // 审批节点根据actType判断
        if (DingTalkNodeTypeEnum.APPROVER.equals(node.getType()) && node.getProperties() != null) {
            DingTalkActTypeEnum actType = node.getProperties().getActType();
            if (actType == null) {
                // actType为null，默认为依次审批
                return ApplyTypeEnum.SEQUENTIAL_APPLY;
            }
            
            switch (actType) {
                case AND:
                    return ApplyTypeEnum.AND_APPLY;
                case OR:
                    return ApplyTypeEnum.OR_APPLY;
                case DEFAULT:
                default:
                    return ApplyTypeEnum.SEQUENTIAL_APPLY;
            }
        }
        
        // 默认依次审批
        return ApplyTypeEnum.SEQUENTIAL_APPLY;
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
     * @return 流程节点记录
     */
    private BWaveProcessNode createProcessNode(Long processId, DingTalkProcessNodeSubmitDTO node, 
                                             int sequence, Map<String, Long> nodeIdToSnowflakeIdMap, 
                                             ApplyTypeEnum applyType, Long userId) {
        BWaveProcessNode processNode = new BWaveProcessNode();
        processNode.setId(IdUtil.getSnowflakeNextId()); // 为每个记录生成新的ID
        processNode.setProcessId(processId);
        processNode.setSequence(sequence);
        processNode.setCacheNodeId(node.getNodeId());
        processNode.setCacheNextNodeId(node.getPrevId());
        processNode.setUserId(userId);
        processNode.setCondition(node.getCondition());
        processNode.setApprovalType(buildApprovalType(node));
        processNode.setApprovalStatus(0); // 0-待审批
        processNode.setApplyType(applyType);
        processNode.setCreateAt(LocalDateTime.now());
        processNode.setUpdateAt(LocalDateTime.now());
        
        return processNode;
    }

    /**
     * 构建审批类型字符串
     * 格式：发起类型+审批类型+抄送
     *
     * @param node 节点
     * @return 审批类型字符串
     */
    private String buildApprovalType(DingTalkProcessNodeSubmitDTO node) {
        StringBuilder approvalType = new StringBuilder();
        
        // 发起类型
        if (DingTalkNodeTypeEnum.START.equals(node.getType())) {
            approvalType.append("START");
        } else if (DingTalkNodeTypeEnum.APPROVER.equals(node.getType())) {
            approvalType.append("APPROVER");
        } else if (DingTalkNodeTypeEnum.NOTIFIER.equals(node.getType())) {
            approvalType.append("NOTIFIER");
        }

        // 审批类型
        if (node.getProperties() != null) {
            if (node.getProperties().getApprovalType() != null) {
                approvalType.append("_").append(node.getProperties().getApprovalType().name());
            }
            if (node.getProperties().getCommonApprover() != null) {
                approvalType.append("_").append(node.getProperties().getCommonApprover().name());
            }
        }

        return approvalType.toString();
    }

    /**
     * 动态分析节点执行顺序，支持任意节点组合和顺序
     * 通过拓扑排序算法确定节点的实际执行顺序
     *
     * @param nodeList 节点列表
     * @param nodeMap 节点映射
     * @return 按执行顺序排列的节点列表
     */
    private List<DingTalkProcessNodeSubmitDTO> analyzeNodeExecutionOrder(List<DingTalkProcessNodeSubmitDTO> nodeList, 
                                                                        Map<String, DingTalkProcessNodeSubmitDTO> nodeMap) {
        // 1. 构建节点依赖关系图
        Map<String, List<String>> dependencies = buildNodeDependencies(nodeList);
        
        // 2. 使用拓扑排序确定执行顺序
        List<DingTalkProcessNodeSubmitDTO> orderedNodes = topologicalSort(nodeList, dependencies, nodeMap);
        
        return orderedNodes;
    }

    /**
     * 构建节点依赖关系图
     * 每个节点的依赖关系基于其prevId字段
     *
     * @param nodeList 节点列表
     * @return 依赖关系图，key为节点ID，value为依赖的节点ID列表
     */
    private Map<String, List<String>> buildNodeDependencies(List<DingTalkProcessNodeSubmitDTO> nodeList) {
        Map<String, List<String>> dependencies = new HashMap<>();
        
        for (DingTalkProcessNodeSubmitDTO node : nodeList) {
            String nodeId = node.getNodeId();
            String prevId = node.getPrevId();
            
            // 初始化当前节点的依赖列表
            dependencies.putIfAbsent(nodeId, new ArrayList<>());
            
            // 如果有前驱节点，建立依赖关系
            if (StringUtils.hasText(prevId)) {
                dependencies.get(nodeId).add(prevId);
            }
        }
        
        return dependencies;
    }

    /**
     * 使用拓扑排序算法确定节点执行顺序
     * 支持复杂的节点依赖关系，包括条件分支和抄送节点
     *
     * @param nodeList 原始节点列表
     * @param dependencies 依赖关系图
     * @param nodeMap 节点映射
     * @return 按执行顺序排列的节点列表
     */
    private List<DingTalkProcessNodeSubmitDTO> topologicalSort(List<DingTalkProcessNodeSubmitDTO> nodeList,
                                                              Map<String, List<String>> dependencies,
                                                              Map<String, DingTalkProcessNodeSubmitDTO> nodeMap) {
        List<DingTalkProcessNodeSubmitDTO> result = new ArrayList<>();
        Map<String, Integer> inDegree = new HashMap<>();
        
        // 1. 计算每个节点的入度
        for (String nodeId : dependencies.keySet()) {
            inDegree.put(nodeId, dependencies.get(nodeId).size());
        }
        
        // 2. 找出所有入度为0的节点（起始节点）
        List<String> queue = new ArrayList<>();
        for (String nodeId : inDegree.keySet()) {
            if (inDegree.get(nodeId) == 0) {
                queue.add(nodeId);
            }
        }
        
        // 3. 拓扑排序
        while (!queue.isEmpty()) {
            // 按节点类型和名称排序，确保稳定的执行顺序
            queue.sort((id1, id2) -> {
                DingTalkProcessNodeSubmitDTO node1 = nodeMap.get(id1);
                DingTalkProcessNodeSubmitDTO node2 = nodeMap.get(id2);
                
                // 首先按节点类型排序
                int typeCompare = getNodeTypePriority(node1.getType()) - getNodeTypePriority(node2.getType());
                if (typeCompare != 0) {
                    return typeCompare;
                }
                
                // 同类型节点按名称排序
                String name1 = node1.getName() != null ? node1.getName() : "";
                String name2 = node2.getName() != null ? node2.getName() : "";
                return name1.compareTo(name2);
            });
            
            String currentId = queue.remove(0);
            DingTalkProcessNodeSubmitDTO currentNode = nodeMap.get(currentId);
            
            if (currentNode != null) {
                result.add(currentNode);
            }
            
            // 4. 更新依赖当前节点的其他节点的入度
            for (String nodeId : dependencies.keySet()) {
                if (dependencies.get(nodeId).contains(currentId)) {
                    inDegree.put(nodeId, inDegree.get(nodeId) - 1);
                    if (inDegree.get(nodeId) == 0) {
                        queue.add(nodeId);
                    }
                }
            }
        }
        
        // 5. 检查是否有循环依赖
        if (result.size() != nodeList.size()) {
            log.warn("检测到循环依赖，部分节点无法排序。原始节点数：{}，排序后节点数：{}", nodeList.size(), result.size());
        }
        
        return result;
    }

    /**
     * 获取节点类型的优先级，用于稳定排序
     * 优先级越小，越先执行
     *
     * @param nodeType 节点类型
     * @return 优先级数值
     */
    private int getNodeTypePriority(DingTalkNodeTypeEnum nodeType) {
        if (nodeType == null) {
            return 999;
        }
        
        switch (nodeType) {
            case START:
                return 1;  // 开始节点优先级最高
            case APPROVER:
                return 2;  // 审批节点
            case NOTIFIER:
                return 3;  // 抄送节点
            case ROUTE:
                return 4;  // 路由节点
            case CONDITION:
                return 5;  // 条件节点
            default:
                return 999; // 未知类型优先级最低
        }
    }

}
