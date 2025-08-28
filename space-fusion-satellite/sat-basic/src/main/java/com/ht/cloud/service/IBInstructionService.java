package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.ins.OperateInsDTO;
import com.ht.cloud.model.dto.ins.QueryApplyInsDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.vo.ins.InstructionCoreDataVo;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-25
 */
public interface IBInstructionService extends IService<BInstruction> {

    Page<BInstruction> getManageList(QueryApplyInsDTO query);

    Long manageCount(QueryApplyInsDTO query);

    List<BInstruction> getOperateInsList(OperateInsDTO dataDto);

    void updateBatchApply(List<BInstruction> batchUpdateInsList);

    void updateBatchVersion(List<BInstruction> batchUpdateInsList);

    InstructionCoreDataVo copyInsCoreData(BInstruction instruction);

}
