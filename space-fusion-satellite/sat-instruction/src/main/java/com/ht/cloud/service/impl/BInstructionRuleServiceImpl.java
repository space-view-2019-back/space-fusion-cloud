package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.BInstructionRuleMapper;
import com.ht.cloud.model.entity.BInstructionRule;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.InstructionStageTypeEnum;
import com.ht.cloud.model.enums.RelationalOperatorsEnum;
import com.ht.cloud.service.IBInstructionRuleService;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.utils.StringUtil;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-03-24
 */
@Service
public class BInstructionRuleServiceImpl extends ServiceImpl<BInstructionRuleMapper, BInstructionRule>
        implements IBInstructionRuleService {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private BInstructionRuleMapper instructionRuleMapper;

    @Override
    public List<BInstructionRule> getEntityByCache(InstructionStageTypeEnum typeEnum, Long satelliteId,
                                                   Long instructionId, Integer instructionType) {
        List<BInstructionRule> ety = lambdaQuery().eq(BInstructionRule::getStageType, typeEnum.getStageType())
                .eq(BInstructionRule::getSatelliteId, satelliteId)
                .eq(ObjectUtils.isNotEmpty(instructionId), BInstructionRule::getAssociatedInstructionId, instructionId)
                .eq(BInstructionRule::getInstructionType, instructionType)
                .eq(BInstructionRule::getStatus, true)
                .orderByAsc(BInstructionRule::getSort).list();

        return ety;
    }

    @Override
    public List<BInstructionRule> getCommonEntityByCache(Long satelliteId) {
        String redisKey = String.format(SatRedisGlobalConstant.HASH_SMC_INSTRUCTION_SEND_RULE_TYPE, satelliteId,
                String.format(StringUtil.RULE_KEY_FMT, InstructionStageTypeEnum.COMMON_BEFORE_JUDGE.getStageType(), InstructionStageTypeEnum.COMMON_AFTER_JUDGE.getStageType()));
        Object redisObj = redisService.get(redisKey);
        if (ObjectUtils.isEmpty(redisObj)) {
            List<BInstructionRule> ety = lambdaQuery()
                    .in(BInstructionRule::getStageType,
                            Arrays.asList(InstructionStageTypeEnum.COMMON_BEFORE_JUDGE.getStageType(), InstructionStageTypeEnum.COMMON_AFTER_JUDGE.getStageType()))
                    .eq(BInstructionRule::getSatelliteId, satelliteId).orderByAsc(BInstructionRule::getSort).list();
            if (CollectionUtil.isNotEmpty(ety)) {
                redisService.set(redisKey, JacksonUtil.toJsonString(ety), 60 * 60 * 6);
            }
            return ety;
        }
        return JacksonUtil.jsonToList(redisObj.toString(), BInstructionRule.class);
    }

    @Override
    public String getCommonBeforExp(Long satelliteId) {
        return instructionRuleMapper.getCommonBeforExp(satelliteId);
    }

    @Override
    public String transExpCalc(String ruleDesc, Boolean expectResult) {
        StringBuffer calcDesc = new StringBuffer();
        String[] paramIdArr = RegexUtil.getNumAndLetter(ruleDesc);
        // 表达式ID及运算符替换
        for (int parIndex = 0; parIndex < paramIdArr.length; parIndex++) {
            String parId = paramIdArr[parIndex];
            // 双数为ID
            if (parIndex % 2 == 0) {
                Long paramId = Long.valueOf(parId);
                BParam param = ServiceUtil.instance.getInstructionValidateService().getParamByCache(paramId);
                int idIndex = ruleDesc.indexOf(parId) + parId.length();
                String apendIdStr = ruleDesc.substring(0, idIndex), parVal = paramIdArr[parIndex + 1];
                // ID字符串
                calcDesc.append(apendIdStr.replaceFirst(parId, param.getParaName()));
                // 截取ID之后的字符串
                ruleDesc = ruleDesc.substring(idIndex);
                int valIndex = ruleDesc.indexOf(parVal) + parVal.length();
                // value 之前的字符串
                String apendValStr = ruleDesc.substring(0, valIndex);
//                            apendValStr = StringUtil.getExpressionDesc(apendValStr);
                String valStr = apendValStr.substring(apendValStr.indexOf(parVal));
                // 解析参数代号描述
                String valDesc = StringUtil.parseProcDesc(param.getProcDesc(), valStr);
                if (null != valDesc) {
                    calcDesc.append(apendValStr.replaceFirst(valStr, valDesc));
                } else {
                    calcDesc.append(apendValStr);
                }
                // 剩余的字符串
                ruleDesc = ruleDesc.substring(valIndex);
            }

        }
        if (StringUtils.isNotEmpty(ruleDesc)) {
            calcDesc.append(ruleDesc);
        }
        String showMsg = calcDesc.toString();
        RelationalOperatorsEnum[] replaceEnum = {RelationalOperatorsEnum.AND, RelationalOperatorsEnum.OR};
        for (RelationalOperatorsEnum rEnum : replaceEnum) {
            showMsg = showMsg.replaceAll(rEnum.getReplaceExp(), "<br/>".concat(rEnum.getDesc()));
        }
        return String.format("待计算表达式：<br/>%s <br/>预期计算结果：%s", showMsg, expectResult);
    }
}
