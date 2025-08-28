package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BInstructionRule;
import com.ht.cloud.model.enums.InstructionStageTypeEnum;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-03-24
 */
public interface IBInstructionRuleService extends IService<BInstructionRule> {

    public List<BInstructionRule> getEntityByCache(InstructionStageTypeEnum typeEnum, Long satelliteId, Long instructionId, Integer instructionType);

    public List<BInstructionRule> getCommonEntityByCache(Long satelliteId);

    String getCommonBeforExp(Long satelliteId);

    String transExpCalc(String ruleDesc, Boolean expectResult);
}
