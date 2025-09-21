package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BInstructionMapper;
import com.ht.cloud.model.dto.ins.OperateInsDTO;
import com.ht.cloud.model.dto.ins.QueryApplyInsDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.vo.ins.InstructionCoreDataVo;
import com.ht.cloud.service.IBInstructionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-25
 */
@Service
public class BInstructionServiceImpl extends ServiceImpl<BInstructionMapper, BInstruction> implements IBInstructionService {

    @Autowired
    private BInstructionMapper instructionMapper;

    @Override
    public Page<BInstruction> getManageList(QueryApplyInsDTO query) {
        return instructionMapper.getManageList(query);
    }

    @Override
    public Long manageCount(QueryApplyInsDTO query) {
        return instructionMapper.manageCount(query);
    }

    @Override
    public List<BInstruction> getOperateInsList(OperateInsDTO dataDto) {

        return instructionMapper.getOperateInsList(dataDto);
    }

    @Override
    public void updateBatchApply(List<BInstruction> batchUpdateInsList) {
        instructionMapper.updateBatchApply(batchUpdateInsList, Boolean.FALSE);
    }

    @Override
    public void updateBatchVersion(List<BInstruction> batchUpdateInsList) {
        instructionMapper.updateBatchApply(batchUpdateInsList, Boolean.TRUE);
    }

    @Override
    public InstructionCoreDataVo copyInsCoreData(BInstruction instruction) {
        return new InstructionCoreDataVo(instruction.getCode(), instruction.getFileCode(), instruction.getName(), instruction.getType(), instruction.getContent(), instruction.getGroupId());
    }


}
