package com.ht.cloud.controller;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.entity.BInstructionRule;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.InstructionStageTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.RelationalOperatorsEnum;
import com.ht.cloud.model.enums.RuleTypeEnum;
import com.ht.cloud.service.IBInstructionRuleService;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.utils.StringUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.RegexUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 指令规则相关接口
 * @author: JiachengLai
 * @create: 2021-04-25
 **/
@Tag(name = "instructionRuleController", description = "提供指令规则校验、打印等功能")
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



    @Operation(summary = "打印规则信息", description = "根据卫星ID打印所有指令规则信息，用于调试和查看")
    @PostMapping(value = "/printRuleInfo")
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
                           throw new InvalidParamException("查找param失败，id:" + rule.getId());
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
                                   throw new InvalidParamException("查找关联 param失败，id:" + rule.getId());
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

    @Operation(summary = "规则校验", description = "对指定卫星的指令规则进行校验，包括通用前判、通用后判等")
    @PostMapping(value = "/check")
    @SatPermission(satellite = true,apiDesc = "规则校验",type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Object> check(Long satelliteId) {
        BSatellite satellite = satelliteService.getById(satelliteId);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionTypeEnum.INDIRECT_INSTRUCTION);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_INSTRUCTION_BLOCK);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_DATA_BLOCK);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionTypeEnum.INDIRECT_INSTRUCTION);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_INSTRUCTION_BLOCK);
        checkStart(satellite, InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionTypeEnum.PROGRAM_CONTROL_DATA_BLOCK);
        return CommonResponse.success("");
    }

    public void checkStart(BSatellite satellite, InstructionStageTypeEnum typeEnum, InstructionTypeEnum instructionTypeEnum) {
        log.info("{}===={}+++++++++++++{}", satellite.getCnName(), typeEnum.getDescription(), instructionTypeEnum.getDesc());
        ServiceUtil.instance.getInstructionRuleService().getEntityByCache(typeEnum, satellite.getId(), null, instructionTypeEnum.getType()).forEach(rule -> {
            if (null != rule.getParamId()) {
                BParam test = ServiceUtil.instance.getParamService().lambdaQuery().eq(BParam::getId, rule.getParamId()).eq(BParam::getSatelliteId, satellite.getId()).last(SatSystemGlobalConstant.LAST_ONE).one();
                log.info("{} 单个==> {}", test.getParaCode(), rule.getRuleDesc());
                log.info("=================");
            } else {
                String ruleDescCalc = rule.getRuleDesc(), ruleDesc = rule.getRuleDesc();
                List<Long> paramIdList = new ArrayList<>();
                StringBuffer calcDesc = new StringBuffer();
                String[] paramIdArr = RegexUtil.getNumAndLetter(ruleDescCalc);
                // 表达式ID及运算符替换
                for (int parIndex = 0; parIndex < paramIdArr.length; parIndex++) {
                    String parId = paramIdArr[parIndex];
                    // 双数为ID
                    if (parIndex % 2 == 0) {
                        Long paramId = Long.valueOf(parId);
                        if (!paramIdList.contains(paramId)) {
                            paramIdList.add(paramId);
                        }
                        BParam param = ServiceUtil.instance.getParamService().lambdaQuery().eq(BParam::getId, paramId).eq(BParam::getSatelliteId, satellite.getId()).last(SatSystemGlobalConstant.LAST_ONE).one();
//                                log.info("{} 表达式==>> {}", paramId, JacksonUtil.toJsonString(param));
                        if (null != param) {
                            int idIndex = ruleDesc.indexOf(parId) + parId.length();
                            String apendIdStr = ruleDesc.substring(0, idIndex), parVal = paramIdArr[parIndex + 1];
                            // ID字符串
                            calcDesc.append(apendIdStr.replaceFirst(parId, param.getParaCode()));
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
                        }
                    }
                    ruleDescCalc = ruleDescCalc.replace(parId, "0");
                }
                if (StringUtils.isNotEmpty(ruleDesc)) {
                    calcDesc.append(ruleDesc);
                }
                // Boolean result = ParamValidateUtil.validateBoolean(ruleDescCalc);
                // log.info("{} =====表达式计算==={}========={}", ruleDescCalc, calcDesc, result);
                log.info("表达式计算==={}", calcDesc);
            }
        });
    }


}