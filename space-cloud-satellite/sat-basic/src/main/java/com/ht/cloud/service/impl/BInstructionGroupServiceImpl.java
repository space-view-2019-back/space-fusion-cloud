package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BInstructionGroupMapper;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BInstructionGroup;
import com.ht.cloud.service.IBInstructionGroupService;
import com.ht.cloud.service.IBInstructionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wang
 * @since 2023-03-02
 */
@Service
public class BInstructionGroupServiceImpl extends ServiceImpl<BInstructionGroupMapper, BInstructionGroup> implements IBInstructionGroupService {

    @Autowired
    private IBInstructionService instructionService;

    @Override
    public Map<Long, String> getGroupMap(Set<Long> insIdSet) {
        Map<Long, Long> insIdMap = instructionService.lambdaQuery().select(BInstruction::getId, BInstruction::getGroupId).in(BInstruction::getId, insIdSet).list()
                .stream().collect(Collectors.toMap(BInstruction::getId, BInstruction::getGroupId));
        Map<Long, String> groupIdMap = lambdaQuery().select(BInstructionGroup::getId, BInstructionGroup::getCode, BInstructionGroup::getName)
                .in(BInstructionGroup::getId, insIdMap.values().stream().collect(Collectors.toSet())).list()
                .stream().collect(Collectors.toMap(BInstructionGroup::getId, BInstructionGroup::showCode));
        Map<Long, String> retMap = new HashMap<>();
        insIdMap.forEach((indId, groupId) -> {
            retMap.put(indId, groupIdMap.get(groupId));
        });
        return retMap;
    }
}
