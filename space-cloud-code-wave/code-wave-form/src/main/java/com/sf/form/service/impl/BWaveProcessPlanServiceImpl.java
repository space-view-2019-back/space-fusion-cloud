package com.sf.form.service.impl;

import cn.hutool.core.util.IdUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.processPlan.ProcessPlanNodeSaveDTO;
import com.sf.form.model.dto.processPlan.ProcessPlanSaveDTO;
import com.sf.form.model.entity.BWaveProcessPlan;
import com.sf.form.dao.mapper.BWaveProcessPlanMapper;
import com.sf.form.model.entity.BWaveProcessPlanNode;
import com.sf.form.model.entity.RWaveProcessPlanNodeJoin;
import com.sf.form.service.IBWaveProcessPlanNodeService;
import com.sf.form.service.IBWaveProcessPlanService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.form.service.IRWaveProcessPlanNodeJoinService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
public class BWaveProcessPlanServiceImpl extends ServiceImpl<BWaveProcessPlanMapper, BWaveProcessPlan> implements IBWaveProcessPlanService {

    @Autowired
    private IBWaveProcessPlanNodeService waveProcessPlanNodeService;

    @Autowired
    private IRWaveProcessPlanNodeJoinService waveProcessPlanNodeJoinService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> saveProcessPlan(ProcessPlanSaveDTO saveDTO) {

        BWaveProcessPlan processPlan = new BWaveProcessPlan();
        processPlan.setId(IdUtil.getSnowflakeNextId());
        processPlan.setName(saveDTO.getName());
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
            waveProcessPlanNode.setProcessPlanId(processPlan.getId());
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
                waveProcessPlanNodeJoin.setProcessPlanNodeId(waveProcessPlanNode.getId());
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
}
