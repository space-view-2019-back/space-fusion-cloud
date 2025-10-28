package com.sf.form.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.processPlan.ProcessPlanNodeSaveDTO;
import com.sf.form.model.dto.processPlan.ProcessPlanSaveDTO;
import com.sf.form.model.entity.BWaveProcessPlanVersion;
import com.sf.form.dao.mapper.BWaveProcessPlanVersionMapper;
import com.sf.form.model.entity.BWaveProcessPlanNode;
import com.sf.form.model.entity.RWaveProcessPlanNodeJoin;
import com.sf.form.service.IBWaveProcessPlanNodeService;
import com.sf.form.service.IBWaveProcessPlanVersionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.form.service.IRWaveProcessPlanNodeJoinService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 流程策划表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
@Service
public class BWaveProcessPlanVersionServiceImpl extends ServiceImpl<BWaveProcessPlanVersionMapper, BWaveProcessPlanVersion> implements IBWaveProcessPlanVersionService {

    @Autowired
    private IBWaveProcessPlanNodeService waveProcessPlanNodeService;

    @Autowired
    private IRWaveProcessPlanNodeJoinService waveProcessPlanNodeJoinService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> saveProcessPlan(ProcessPlanSaveDTO saveDTO) {

        BWaveProcessPlanVersion processPlan = new BWaveProcessPlanVersion();
        processPlan.setId(IdUtil.getSnowflakeNextId());
        processPlan.setVersionName(saveDTO.getName());
        processPlan.setCreateBy(saveDTO.getLoginId());
        processPlan.setCreateAt(LocalDateTime.now());

        List<ProcessPlanNodeSaveDTO> processPlanNodeList = saveDTO.getProcessPlanNodeList();
        // 校验是否存在sequence不连续
        // 按照 sequence 排序
        List<ProcessPlanNodeSaveDTO> sortedNodes = processPlanNodeList.stream()
                .sorted((o1, o2) -> Integer.compare(o1.getSequence(), o2.getSequence()))
                .collect(Collectors.toList());

        List<BWaveProcessPlanNode> waveProcessPlanNodeSaveList = new ArrayList<>();
        List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinSaveList = new ArrayList<>();
        // 校验 sequence 是否连续 和 组装数据
        for (int i = 0; i < sortedNodes.size(); i++) {
            ProcessPlanNodeSaveDTO processPlanNodeSaveDTO = sortedNodes.get(i);
            if (processPlanNodeSaveDTO.getSequence() != i + 1) {
                // 如果发现不连续，可以抛出异常或返回错误信息
                throw new InvalidParamException("流程节点顺序不连续");
            }
            BWaveProcessPlanNode waveProcessPlanNode = new BWaveProcessPlanNode();
            waveProcessPlanNode.setId(IdUtil.getSnowflakeNextId());
            waveProcessPlanNode.setProcessPlanVersionId(processPlan.getId());
            waveProcessPlanNode.setSequence(processPlanNodeSaveDTO.getSequence());
            waveProcessPlanNode.setCode(processPlanNodeSaveDTO.getCode());
            waveProcessPlanNode.setName(processPlanNodeSaveDTO.getName());
            waveProcessPlanNode.setCreateBy(saveDTO.getLoginId());
            waveProcessPlanNode.setCreateAt(LocalDateTime.now());
            waveProcessPlanNodeSaveList.add(waveProcessPlanNode);

            List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinList = processPlanNodeSaveDTO.getProcessPlanNodeJoinList().stream().map(processPlanNodeJoinSaveDTO -> {
                RWaveProcessPlanNodeJoin waveProcessPlanNodeJoin = new RWaveProcessPlanNodeJoin();
                waveProcessPlanNodeJoin.setId(IdUtil.getSnowflakeNextId());
                waveProcessPlanNodeJoin.setProcessPlanId(processPlan.getId());
                waveProcessPlanNodeJoin.setProcessPlanVersionId(waveProcessPlanNode.getId());
                waveProcessPlanNodeJoin.setTargetProcessId(processPlanNodeJoinSaveDTO.getTargetProcessId());
                waveProcessPlanNodeJoin.setCreateBy(saveDTO.getLoginId());
                waveProcessPlanNodeJoin.setCreateAt(LocalDateTime.now());
                return waveProcessPlanNodeJoin;
            }).toList();
            waveProcessPlanNodeJoinSaveList.addAll(waveProcessPlanNodeJoinList);
        }
        // 组装waveProcessPlanNodeSaveList中的BWaveProcessPlanNode的nextNodeId
        for (int i = 0; i < waveProcessPlanNodeSaveList.size(); i++) {
            BWaveProcessPlanNode waveProcessPlanNode = waveProcessPlanNodeSaveList.get(i);
            if (i < waveProcessPlanNodeSaveList.size() - 1) {
                waveProcessPlanNode.setNextNodeId(waveProcessPlanNodeSaveList.get(i + 1).getId());
            } else {
                waveProcessPlanNode.setNextNodeId(null);
            }
        }

        boolean saveProcessPlanResult = save(processPlan);
        if (!saveProcessPlanResult) {
            throw new InvalidParamException("保存流程策划失败");
        }
        boolean saveWaveProcessPlanNodeResult = waveProcessPlanNodeService.saveBatch(waveProcessPlanNodeSaveList);
        if (!saveWaveProcessPlanNodeResult) {
            throw new InvalidParamException("保存流程策划节点失败");
        }
        boolean saveWaveProcessPlanNodeJoinResult = waveProcessPlanNodeJoinService.saveBatch(waveProcessPlanNodeJoinSaveList);
        if (!saveWaveProcessPlanNodeJoinResult) {
            throw new InvalidParamException("保存流程策划节点关联流程失败");
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> updateProcessPlan(ProcessPlanSaveDTO updateDTO) {
        // 1. 参数校验
        if (updateDTO.getId() == null) {
            throw new InvalidParamException("流程策划ID不能为空");
        }

        // 2. 查询现有流程策划
        BWaveProcessPlanVersion existingPlan = getById(updateDTO.getId());
        if (existingPlan == null) {
            throw new InvalidParamException("流程策划不存在");
        }

        // 3. 更新基本信息
        existingPlan.setVersionName(updateDTO.getName());
        existingPlan.setUpdateBy(updateDTO.getLoginId());
        existingPlan.setUpdateAt(LocalDateTime.now());
        updateById(existingPlan);

        // 4. 删除所有旧节点和关联（先删关联，后删节点）
        boolean removeNodeJoin = waveProcessPlanNodeJoinService.remove(
                new LambdaQueryWrapper<RWaveProcessPlanNodeJoin>()
                        .eq(RWaveProcessPlanNodeJoin::getProcessPlanId, updateDTO.getId()));
        if (!removeNodeJoin) {
            throw new InvalidParamException("处理流程策划节点关联失败");
        }
        boolean removePlanNode = waveProcessPlanNodeService.remove(
                new LambdaQueryWrapper<BWaveProcessPlanNode>()
                        .eq(BWaveProcessPlanNode::getProcessPlanVersionId, updateDTO.getId()));
        if (!removePlanNode) {
            throw new InvalidParamException("处理流程策划节点失败");
        }

        // 5. 重新构建节点（与保存逻辑相同）
        List<ProcessPlanNodeSaveDTO> processPlanNodeList = updateDTO.getProcessPlanNodeList();
        // 按照 sequence 排序
        List<ProcessPlanNodeSaveDTO> sortedNodes = processPlanNodeList.stream()
                .sorted((o1, o2) -> Integer.compare(o1.getSequence(), o2.getSequence()))
                .collect(Collectors.toList());

        List<BWaveProcessPlanNode> waveProcessPlanNodeSaveList = new ArrayList<>();
        List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinSaveList = new ArrayList<>();

        // 校验 sequence 是否连续 和 组装数据
        for (int i = 0; i < sortedNodes.size(); i++) {
            ProcessPlanNodeSaveDTO processPlanNodeSaveDTO = sortedNodes.get(i);
            if (processPlanNodeSaveDTO.getSequence() != i + 1) {
                throw new InvalidParamException("流程节点顺序不连续");
            }

            BWaveProcessPlanNode waveProcessPlanNode = new BWaveProcessPlanNode();
            waveProcessPlanNode.setId(IdUtil.getSnowflakeNextId());
            waveProcessPlanNode.setProcessPlanVersionId(updateDTO.getId());
            waveProcessPlanNode.setSequence(processPlanNodeSaveDTO.getSequence());
            waveProcessPlanNode.setCode(processPlanNodeSaveDTO.getCode());
            waveProcessPlanNode.setName(processPlanNodeSaveDTO.getName());
            waveProcessPlanNode.setCreateBy(updateDTO.getLoginId());
            waveProcessPlanNode.setCreateAt(LocalDateTime.now());
            waveProcessPlanNode.setUpdateBy(updateDTO.getLoginId());
            waveProcessPlanNode.setUpdateAt(LocalDateTime.now());
            waveProcessPlanNodeSaveList.add(waveProcessPlanNode);

            List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinList = processPlanNodeSaveDTO.getProcessPlanNodeJoinList().stream()
                    .map(processPlanNodeJoinSaveDTO -> {
                        RWaveProcessPlanNodeJoin waveProcessPlanNodeJoin = new RWaveProcessPlanNodeJoin();
                        waveProcessPlanNodeJoin.setId(IdUtil.getSnowflakeNextId());
                        waveProcessPlanNodeJoin.setProcessPlanId(updateDTO.getId());
                        waveProcessPlanNodeJoin.setProcessPlanVersionId(waveProcessPlanNode.getId());
                        waveProcessPlanNodeJoin.setTargetProcessId(processPlanNodeJoinSaveDTO.getTargetProcessId());
                        waveProcessPlanNodeJoin.setCreateBy(updateDTO.getLoginId());
                        waveProcessPlanNodeJoin.setCreateAt(LocalDateTime.now());
                        waveProcessPlanNodeJoin.setUpdateBy(updateDTO.getLoginId());
                        waveProcessPlanNodeJoin.setUpdateAt(LocalDateTime.now());
                        return waveProcessPlanNodeJoin;
                    })
                    .collect(Collectors.toList());
            waveProcessPlanNodeJoinSaveList.addAll(waveProcessPlanNodeJoinList);
        }

        // 6. 组装 next_node_id
        for (int i = 0; i < waveProcessPlanNodeSaveList.size(); i++) {
            BWaveProcessPlanNode waveProcessPlanNode = waveProcessPlanNodeSaveList.get(i);
            if (i < waveProcessPlanNodeSaveList.size() - 1) {
                waveProcessPlanNode.setNextNodeId(waveProcessPlanNodeSaveList.get(i + 1).getId());
            } else {
                waveProcessPlanNode.setNextNodeId(null);
            }
        }

        // 7. 批量保存节点和关联
        boolean saveWaveProcessPlanNodeResult = waveProcessPlanNodeService.saveBatch(waveProcessPlanNodeSaveList);
        if (!saveWaveProcessPlanNodeResult) {
            throw new InvalidParamException("保存流程策划节点失败");
        }

        boolean saveWaveProcessPlanNodeJoinResult = waveProcessPlanNodeJoinService.saveBatch(waveProcessPlanNodeJoinSaveList);
        if (!saveWaveProcessPlanNodeJoinResult) {
            throw new InvalidParamException("保存流程策划节点关联流程失败");
        }

        return CommonResponse.success();
    }
}
