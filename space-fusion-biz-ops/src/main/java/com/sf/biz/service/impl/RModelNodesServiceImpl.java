package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.RModelNodes;
import com.sf.biz.dao.mapper.RModelNodesMapper;
import com.sf.biz.service.IRModelNodesService;
import com.sf.biz.model.dto.ModelNodeAmountSummaryDTO;
import com.sf.biz.model.dto.ModelNodePageQueryDTO;
import com.sf.biz.model.vo.ModelNodePageVO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 型号节点关联表，用于记录各型号下节点的金额 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RModelNodesServiceImpl extends ServiceImpl<RModelNodesMapper, RModelNodes> implements IRModelNodesService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateModelNodes(Long modelId, List<ModelNodeAmountSummaryDTO.ModelNodeInfo> nodeInfoList, Long loginUserId) {
        log.info("开始保存或更新型号节点信息，modelId: {}, 节点数量: {}", modelId, nodeInfoList.size());

        // 获取当前型号下的所有节点
        List<RModelNodes> existingNodes = getByModelId(modelId);
        Map<Long, RModelNodes> existingNodeMap = existingNodes.stream()
                .collect(Collectors.toMap(RModelNodes::getNodeId, node -> node));

        LocalDateTime now = LocalDateTime.now();

        // 准备要保存或更新的节点列表
        List<RModelNodes> nodesToSaveOrUpdate = nodeInfoList.stream().map(nodeInfo -> {
            RModelNodes node = existingNodeMap.get(nodeInfo.getNodeId());
            if (node != null) {
                // 更新现有节点
                node.setNodeType(nodeInfo.getNodeType());
                node.setNodeAmount(nodeInfo.getNodeAmount());
                node.setUpdatedAt(now);
                node.setUpdatedBy(loginUserId);
            } else {
                // 创建新节点
                node = new RModelNodes()
                        .setModelId(modelId)
                        .setNodeId(nodeInfo.getNodeId())
                        .setNodeType(nodeInfo.getNodeType())
                        .setNodeAmount(nodeInfo.getNodeAmount())
                        .setCreatedAt(now)
                        .setCreatedBy(loginUserId)
                        .setUpdatedAt(now)
                        .setUpdatedBy(loginUserId);
            }
            return node;
        }).collect(Collectors.toList());

        // 批量保存或更新
        if (CollectionUtil.isNotEmpty(nodesToSaveOrUpdate)) {
            this.saveOrUpdateBatch(nodesToSaveOrUpdate);
            log.info("成功保存或更新 {} 个型号节点", nodesToSaveOrUpdate.size());
        }

        // 删除不在当前列表中的节点
        List<Long> currentNodeIds = nodeInfoList.stream()
                .map(ModelNodeAmountSummaryDTO.ModelNodeInfo::getNodeId)
                .collect(Collectors.toList());
        
        List<Long> nodeIdsToDelete = existingNodes.stream()
                .map(RModelNodes::getNodeId)
                .filter(nodeId -> !currentNodeIds.contains(nodeId))
                .collect(Collectors.toList());

        if (CollectionUtil.isNotEmpty(nodeIdsToDelete)) {
            LambdaQueryWrapper<RModelNodes> deleteWrapper = new LambdaQueryWrapper<>();
            deleteWrapper.eq(RModelNodes::getModelId, modelId)
                    .in(RModelNodes::getNodeId, nodeIdsToDelete);
            this.remove(deleteWrapper);
            log.info("删除了 {} 个不再关联的型号节点", nodeIdsToDelete.size());
        }
    }

    @Override
    public List<RModelNodes> getByModelId(Long modelId) {
        LambdaQueryWrapper<RModelNodes> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RModelNodes::getModelId, modelId);
        return this.list(queryWrapper);
    }

    @Override
    public Page<ModelNodePageVO> pageQuery(ModelNodePageQueryDTO queryDTO) {
        log.info("开始分页查询型号节点金额信息，查询条件: {}", queryDTO);

        // 参数验证和默认值设置
        if (queryDTO.getPageNum() == null || queryDTO.getPageNum() < 1) {
            queryDTO.setPageNum(1);
        }
        if (queryDTO.getPageSize() == null || queryDTO.getPageSize() < 1) {
            queryDTO.setPageSize(10);
        }
        if (StrUtil.isBlank(queryDTO.getOrderBy())) {
            queryDTO.setOrderBy("updatedAt");
        }
        if (StrUtil.isBlank(queryDTO.getOrderDirection())) {
            queryDTO.setOrderDirection("desc");
        }

        // 创建分页对象
        Page<ModelNodePageVO> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());

        // 调用Mapper进行分页查询
        Page<ModelNodePageVO> result = baseMapper.pageQuery(page, queryDTO);

        log.info("分页查询完成，总记录数: {}, 当前页: {}, 每页大小: {}", 
                result.getTotal(), result.getCurrent(), result.getSize());

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RModelNodes editModelNode(Long nodeId, String nodeType, BigDecimal nodeAmount, Long loginUserId) {
        log.info("开始编辑型号节点，nodeId: {}, 节点性质: {}, 新金额: {}", nodeId, nodeType, nodeAmount);

        // 获取现有节点信息
        RModelNodes existingNode = this.getById(nodeId);
        if (existingNode == null) {
            throw new RuntimeException("型号节点不存在，ID: " + nodeId);
        }

        // 更新节点信息
        existingNode.setNodeType(nodeType);
        existingNode.setNodeAmount(nodeAmount);
        existingNode.setUpdatedAt(LocalDateTime.now());
        existingNode.setUpdatedBy(loginUserId);

        // 保存更新
        this.updateById(existingNode);

        log.info("成功编辑型号节点，nodeId: {}, 节点性质: {}, 新金额: {}", 
                nodeId, nodeType, nodeAmount);

        return existingNode;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long deleteModelNode(Long nodeId, Long loginUserId) {
        log.info("开始删除型号节点，nodeId: {}", nodeId);

        // 获取现有节点信息
        RModelNodes existingNode = this.getById(nodeId);
        if (existingNode == null) {
            throw new RuntimeException("型号节点不存在，ID: " + nodeId);
        }

        Long modelId = existingNode.getModelId();

        // 删除节点
        this.removeById(nodeId);

        log.info("成功删除型号节点，nodeId: {}, modelId: {}, 金额: {}", 
                nodeId, modelId, existingNode.getNodeAmount());

        return modelId;
    }
}
