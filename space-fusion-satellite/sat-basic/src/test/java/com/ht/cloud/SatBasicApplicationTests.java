package com.ht.cloud;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.watch.DingHandleConfigDTO;
import com.ht.cloud.model.bo.watch.WatchRuleHandleConfigDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.model.enums.OperateType;
import com.ht.cloud.model.enums.WatchDataType;
import com.ht.cloud.model.vo.rule.RuleCalcExpVo;
import com.ht.cloud.service.*;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/

@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatBasicApplicationTests {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBParamRuleService paramRuleService;

    @Autowired
    private IBWatchApplyCacheService watchApplyCacheService;

    @Autowired
    private IBWatchRuleService watchRuleService;

    @Autowired
    private IBParamService paramService;


    @Test
    public void fixParamExpRule() {

        watchRuleService.lambdaQuery().isNotNull(BWatchRule::getChineseFormula).list().forEach(item -> {
            try {
                RuleCalcExpVo calcExpVo = watchRuleService.analysisExp(item.getFormula(), item.getSatelliteId());
                String chineseFormula = watchRuleService.transToChineseExp(calcExpVo);
                watchRuleService.lambdaUpdate().eq(BWatchRule::getId, item.getId()).set(BWatchRule::getChineseFormula, chineseFormula).update();
//                log.info("{} 转换为： {}",item.getFormula(),chineseFormula);
            } catch (Exception e) {
                log.error(item.getFormula() + "转换错误");
            }

        });
    }

    @Test
    public void fixParamRule() {

        WatchRuleHandleConfigDTO watchRuleHandleConfigDTO = new WatchRuleHandleConfigDTO();
        watchRuleHandleConfigDTO.setAutoHandle(Boolean.FALSE);

        Map<Long, BParam> paramMap = paramService.list().stream().collect(Collectors.toMap(BParam::getId, e -> e));

        paramRuleService.lambdaQuery()
                .list().stream().collect(Collectors.groupingBy(BParamRule::getSatelliteId)).forEach((satId, paramList) -> {
                    BSatellite satellite = satelliteService.getById(satId);
                    if (!satellite.getStatus()) {
                        return;
                    }
                    log.info("加载 {} 旧参数规则", satellite.getCnName());

                    DingHandleConfigDTO handleConfigDTO = new DingHandleConfigDTO(true, StrUtil.EMPTY, Arrays.asList(satellite.getOperationsManager()));
                    watchRuleHandleConfigDTO.setDingHandleConfig(handleConfigDTO);

                    // 关联参数
                    List<BParamRule> mainParamRuleList = paramList.stream().filter(item -> item.getIsAssociated() && StrUtil.isNotBlank(item.getAssociateRuleId())).collect(Collectors.toList());

                    Map<Long, List<BParamRule>> subParamRuleMap = new HashMap<>();
                    Set<Long> hasJoinRuleIdSet = new HashSet<>();
                    Set<Long> joinIdSet = new HashSet<>();
                    mainParamRuleList.forEach(item -> {
                        Arrays.stream(item.getAssociateRuleId().split(",")).forEach(sid -> {
                            hasJoinRuleIdSet.add(Long.valueOf(sid));
                            joinIdSet.add(Long.valueOf(sid));
                        });
                        joinIdSet.add(item.getId());
                    });

                    List<BParamRule> joinParamRuleList = paramList.stream().filter(item -> hasJoinRuleIdSet.contains(item.getId())).collect(Collectors.toList());
                    Map<Long, BParamRule> joinParamRuleMap = joinParamRuleList.stream().collect(Collectors.toMap(BParamRule::getId, e -> e));

                    mainParamRuleList.forEach(item -> {
                        Arrays.stream(item.getAssociateRuleId().split(",")).forEach(sid -> {
                            Long ruleId = Long.valueOf(sid);
                            BParamRule rule = joinParamRuleMap.get(ruleId);
                            if (ObjectUtil.isNotNull(rule)) {
                                List<BParamRule> checkList = subParamRuleMap.get(item.getId());
                                if (CollectionUtil.isEmpty(checkList)) {
                                    checkList = new ArrayList<>();
                                    subParamRuleMap.put(item.getId(), checkList);
                                }
                                checkList.add(joinParamRuleMap.get(ruleId));
                            }
                        });
                    });

                    // 正常参数
                    List<BParamRule> unJoinParamRuleList = paramList.stream().filter(item -> !joinIdSet.contains(item.getId())).collect(Collectors.toList());
                    // RuleTypeEnum
                    List<BWatchRule> watchRules = transRule(unJoinParamRuleList, watchRuleHandleConfigDTO, paramMap);
                    List<BWatchRule> mainWatchRules = mainParamRuleList.stream().map(item -> {
                        BWatchRule watchRule = item.transRule(watchRuleHandleConfigDTO);
                        watchRule.setRuleTitle(paramMap.get(item.getParamId()).getParaName() + "--异常判断");
                        watchRule.setRuleDesc(watchRule.getRuleTitle());
                        List<BParamRule> subList = subParamRuleMap.get(item.getId());
                        if (CollectionUtil.isNotEmpty(subList)) {
                            String joinFormula = StrUtil.join("&&", transRule(subList, watchRuleHandleConfigDTO, paramMap).stream().map(subItem -> subItem.getFormula()).collect(Collectors.toList()));
                            watchRule.setFormulaResult(Boolean.TRUE);
                            watchRule.setFormula(String.format("(%s&&%s)", watchRule.getFormula(), joinFormula));
                        } else {
                            watchRule.setFormula(String.format("(%s)", watchRule.getFormula()));
                        }
                        if (watchRule.getFormulaResult()) {
                            watchRule.setSuccessHandleConfig(watchRule.getFailHandleConfig());
                            watchRule.setFailHandleConfig(null);
                        }

                        return watchRule;
                    }).collect(Collectors.toList());

                    watchRules.addAll(mainWatchRules);
                    LocalDateTime now = LocalDateTime.now();
                    List<BWatchApplyCache> watchApplyCacheList = watchRules.stream().map(iem -> {
                        BWatchApplyCache watchApplyCache = BWatchApplyCache.newApplyCache(iem);
                        watchApplyCache.setRuleId(iem.getId());
                        watchApplyCache.setOperateType(OperateType.ADD);
                        watchApplyCache.setApplyStatus(ApplyStatus.APPLY_SUCCESS);
                        watchApplyCache.setCreateTime(now);
                        watchApplyCache.setDataType(WatchDataType.PARAM);
                        watchApplyCache.setUpdateTime(now);
                        return watchApplyCache;
                    }).collect(Collectors.toList());
                    watchApplyCacheService.saveBatch(watchApplyCacheList);
                    watchRuleService.saveBatch(watchRules);
                });

    }

    private List<BWatchRule> transRule(List<BParamRule> paramRuleList, WatchRuleHandleConfigDTO watchRuleHandleConfigDTO, Map<Long, BParam> paramMap) {
        return paramRuleList.stream().filter(item -> ObjectUtil.isNotNull(paramMap.get(item.getParamId()))).map(item -> {
            BWatchRule watchRule = item.transRule(watchRuleHandleConfigDTO);
            watchRule.setRuleTitle(paramMap.get(item.getParamId()).getParaName() + "--异常判断");
            watchRule.setRuleDesc(watchRule.getRuleTitle());
            return watchRule;
        }).collect(Collectors.toList());
    }

}
