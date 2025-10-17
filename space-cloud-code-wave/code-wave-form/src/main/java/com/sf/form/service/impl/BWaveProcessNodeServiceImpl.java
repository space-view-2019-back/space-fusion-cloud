package com.sf.form.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.dao.mapper.BWaveProcessNodeMapper;
import com.sf.form.model.entity.BWaveProcessNode;
import com.sf.form.service.IBWaveProcessNodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 流程节点表 服务实现类
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BWaveProcessNodeServiceImpl extends ServiceImpl<BWaveProcessNodeMapper, BWaveProcessNode> implements IBWaveProcessNodeService {

    @Override
    public List<BWaveProcessNode> getNodesByProcessId(Long processId) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }

        LambdaQueryWrapper<BWaveProcessNode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveProcessNode::getProcessId, processId)
                   .orderByAsc(BWaveProcessNode::getSequence);

        return this.list(queryWrapper);
    }

    @Override
    public BWaveProcessNode getNodeByProcessIdAndSequence(Long processId, Integer sequence) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }
        if (sequence == null) {
            throw new InvalidParamException("序号不能为空");
        }

        LambdaQueryWrapper<BWaveProcessNode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveProcessNode::getProcessId, processId)
                   .eq(BWaveProcessNode::getSequence, sequence);

        return this.getOne(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNodeApprovalStatus(Long nodeId, Integer approvalStatus) {
        if (nodeId == null) {
            throw new InvalidParamException("节点ID不能为空");
        }
        if (approvalStatus == null) {
            throw new InvalidParamException("审批状态不能为空");
        }

        BWaveProcessNode node = this.getById(nodeId);
        if (node == null) {
            throw new InvalidParamException("节点不存在，节点ID：" + nodeId);
        }

        node.setApprovalStatus(approvalStatus);
        node.setUpdateAt(LocalDateTime.now());

        this.updateById(node);
        log.info("节点审批状态更新成功，节点ID：{}，审批状态：{}", nodeId, approvalStatus);
    }

    @Override
    public List<BWaveProcessNode> getNodesByProcessIdAndSequence(Long processId, Integer sequence) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }
        if (sequence == null) {
            throw new InvalidParamException("序号不能为空");
        }

        LambdaQueryWrapper<BWaveProcessNode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveProcessNode::getProcessId, processId)
                   .eq(BWaveProcessNode::getSequence, sequence);

        return this.list(queryWrapper);
    }
}
