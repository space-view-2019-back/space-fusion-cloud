package com.ht.cloud.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.RuleTypeConstant;
import com.ht.cloud.model.entity.BInstructionRule;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.InstructionStageTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.RelationalOperatorsEnum;
import com.ht.cloud.model.enums.RuleTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.ParamValidateUtil;
import com.ht.cloud.utils.StringUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-25
 **/

@Slf4j
@RestController
@RequestMapping("/insRule")
public class InstructionRuleController {

    @Autowired
    public IBInstructionRuleService instructionRuleService;

    @Autowired
    public IBParamService paramService;

    @Autowired
    public IBSatelliteService satelliteService;

    @Autowired
    public InstructionValidateService instructionValidateService;

    @Autowired
    public IRedisService redisService;

    @Autowired
    public IBProviderService providerService;

    /**
     * 增加指令规则
     */
    public CommonResponse<String> saveOrUpdate(@RequestParam String condition) {
        BInstructionRule addIns = JacksonUtil.parseObject(condition, BInstructionRule.class);
        /* 表达式校验*/
        if (RuleTypeConstant.EXPRESSION_CALC == addIns.getRuleType()) {
            String ruleDesc = addIns.getRuleDesc();
            // 没有配置表达式
            if (StringUtils.isEmpty(ruleDesc)) {
                return CommonResponse.error("必须配置表达式");
            }
            String[] paramIdArr = RegexUtil.getNumAndLetter(ruleDesc);
            // 正常ID值替换
            for (int parIndex = 0; parIndex < paramIdArr.length; parIndex++) {
                String parId = paramIdArr[parIndex];
                // 双数为ID
                if (parIndex % 2 == 0) {
                    ruleDesc = ruleDesc.replace(parId, "0");
                }
            }
            Boolean result = ParamValidateUtil.validateBoolean(ruleDesc);
            if (null == result) {
                return CommonResponse.error("表达式配置错误");
            }
        }
        if (null == addIns.getId()) {
            addIns.setStatus(true);
        }
        Map<Long, Long> satMap = new HashMap<>();
        satMap.put(addIns.getSatelliteId(), addIns.getSatelliteId());
        CommonResponse<String> result = validateSatelliteStatus(satMap);
        if (!result.isStatus()) {
            return result;
        }
        String redisKey =
                String.format(RedisGlobalConstant.HASH_SMC_INSTRUCTION_SEND_RULE_TYPE, addIns.getSatelliteId(),
                        String.format(StringUtil.RULE_KEY_FMT, addIns.getStageType(), addIns.getInstructionType()),
                        addIns.getAssociatedInstructionId());
        /* 检查正确，移除对应的缓存信息 */
        redisService.del(redisKey);
        /* 数据更新 */
        instructionRuleService.saveOrUpdate(addIns);
        return CommonResponse.success();
    }


    /**
     * 修改指令规则状态
     */
    public CommonResponse<String> changeStatus(@RequestParam("ids") List<Long> ids,
                                               @RequestParam("isEnable") boolean isEnable) {
        List<BInstructionRule> insRulsList = instructionRuleService.lambdaQuery().in(BInstructionRule::getId, ids)
                .eq(BInstructionRule::getStatus, !isEnable).list();
        if (CollectionUtil.isEmpty(insRulsList)) {
            return CommonResponse.success();
        }
        Map<String, Long> ruleMap = new HashMap<>();
        Map<Long, Long> satMap = new HashMap<>();
        insRulsList.stream().forEach(item -> {
            String redisKey =
                    String.format(RedisGlobalConstant.HASH_SMC_INSTRUCTION_SEND_RULE_TYPE, item.getSatelliteId(),
                            String.format(StringUtil.RULE_KEY_FMT, item.getStageType(), item.getInstructionType()),
                            item.getAssociatedInstructionId());
            ruleMap.put(redisKey, item.getSatelliteId());
            satMap.put(item.getSatelliteId(), item.getSatelliteId());
        });
        CommonResponse<String> result = validateSatelliteStatus(satMap);
        if (!result.isStatus()) {
            return result;
        }
        /* 检查正确，移除对应的缓存信息 */
        redisService.del(ruleMap.keySet().stream().collect(Collectors.toList()));
        /* 数据更新 */
        instructionRuleService.lambdaUpdate().in(BInstructionRule::getId, ids)
                .eq(BInstructionRule::getStatus, !isEnable).set(BInstructionRule::getStatus, isEnable).update();
        return CommonResponse.success();
    }

    /**
     * @param satMap
     * @return
     */
    private CommonResponse<String> validateSatelliteStatus(Map<Long, Long> satMap) {
        /*检查供应商下的卫星是否过境*/
        for (Long satId : satMap.keySet()) {
            String telemetryKey =
                    String.format(RedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_TELEMETRY_PLAN, satId);
            Object objData = redisService.get(telemetryKey);
            if (null != objData) {
                Object satObj = redisService.hGet(RedisGlobalConstant.HASH_SMC_COMMON_BSATELLITE, satId.toString());
                if (null != satObj) {
                    BSatellite sat = JacksonUtil.parseObject(satObj.toString(), BSatellite.class);
                    return CommonResponse.error(sat.getCnName() + " 正在过境，请稍后修改");
                }
                return CommonResponse.error("卫星正在过境，请稍后修改");
            }
        }
        return CommonResponse.success();
    }

    @RequestMapping(value = "/printRuleInfo")
    @SaCheckPermission(value = "内部使用")
    public CommonResponse<String> printRuleInfo(@RequestParam("satId") Long satId) {
        BSatellite satellite = satelliteService.getById(satId);
        List<BInstructionRule> instructionRuleList = instructionRuleService.lambdaQuery().eq(BInstructionRule::getSatelliteId, satId).eq(BInstructionRule::getStatus, Boolean.TRUE).list();
        List<BParam> paramList = paramService.lambdaQuery().eq(BParam::getSatelliteId, satId).list();
        Map<Long, BParam> paramMap = paramList.stream().collect(Collectors.toMap(BParam::getId, e -> e));
        Map<Integer, List<BInstructionRule>> insTypeMap = instructionRuleList.stream().collect(Collectors.groupingBy(BInstructionRule::getInstructionType));

        insTypeMap.forEach((insType, ruleList) -> {
            log.info("{} 加载============={}==================", satellite.getCnName(), InstructionTypeEnum.getEnum(insType).getDesc());
            Map<InstructionStageTypeEnum, List<BInstructionRule>> stageTypeMap = ruleList.stream().collect(Collectors.groupingBy(BInstructionRule::getStageType));
            stageTypeMap.forEach((stageType, curList) -> {
                log.info("加载{}", stageType.getDescription());
                curList.forEach(rule -> {
                    if (ObjectUtils.isNotEmpty(rule.getParamId())) {
                        BParam bParam = paramMap.get(rule.getParamId());
                        if (null == bParam) {
                            throw new RuntimeException("查找param失败，id:" + rule.getId());
                        }
                        RuleTypeEnum ruleTypeEnum = RuleTypeEnum.getEnum(rule.getRuleType());
                        log.info("参数{}，类型： {}, 规则：{}", bParam.getParaCode() + "_" + bParam.getParaName(), ruleTypeEnum.getDescription(), rule.getRuleDesc());
                    } else {
                        String ruleDesc = rule.getRuleDesc();
                        String[] paramIdArr = RegexUtil.getNumAndLetter(ruleDesc);
                        StringBuffer calcDesc = new StringBuffer();
                        // 表达式ID及运算符替换
                        for (int parIndex = 0; parIndex < paramIdArr.length; parIndex++) {
                            String parId = paramIdArr[parIndex];
                            // 双数为ID
                            if (parIndex % 2 == 0) {
                                Long paramId = Long.valueOf(parId);
                                BParam param = paramMap.get(paramId);
                                if (null != param) {
                                    int idIndex = ruleDesc.indexOf(parId) + parId.length();
                                    String apendIdStr = ruleDesc.substring(0, idIndex), parVal = paramIdArr[parIndex + 1];
                                    // ID字符串
                                    calcDesc.append(apendIdStr.replaceFirst(parId, param.getParaCode() + "_" + param.getParaName()));
                                    // 截取ID之后的字符串
                                    ruleDesc = ruleDesc.substring(idIndex);
                                    int valIndex = ruleDesc.indexOf(parVal) + parVal.length();
                                    // value 之前的字符串
                                    String apendValStr = ruleDesc.substring(0, valIndex);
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
                                } else {
                                    throw new RuntimeException("查找关联 param失败，id:" + rule.getId());
                                }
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
                        log.info("关联判读： {}", showMsg);
                    }
                });
            });
        });
        return CommonResponse.success();
    }

}