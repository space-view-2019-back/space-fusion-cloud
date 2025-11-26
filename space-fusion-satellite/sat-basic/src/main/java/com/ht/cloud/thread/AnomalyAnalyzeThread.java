package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.watch.AiWatchRuleNotifyConfig;
import com.ht.cloud.model.bo.watch.DingHandleConfigDTO;
import com.ht.cloud.model.bo.watch.WatchRuleHandleConfigDTO;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.dto.QueryParamDataDTO;
import com.ht.cloud.model.entity.BAnomalyAnalyzeTask;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.param.AnomalyAnalyzeParamVo;
import com.ht.cloud.model.vo.param.AnomalyResult;
import com.ht.cloud.utils.SatHttpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
public class AnomalyAnalyzeThread extends Thread {

    private BAnomalyAnalyzeTask anomalyAnalyzeTask;

    private BSatellite satellite;

    private AtomicInteger updateCount;
    private AtomicInteger addCount;



    public AnomalyAnalyzeThread(Long taskId) {
//        initThread(taskId);

    }

    private void initThread(Long taskId) {
        updateCount = new AtomicInteger(0);
        addCount = new AtomicInteger(0);
        /* 初始化如队列 */
        anomalyAnalyzeTask = ServiceUtil.instance.getAnomalyAnalyzeTaskService().getById(taskId);
        if (ObjectUtil.isNotNull(anomalyAnalyzeTask)) {
            satellite = ServiceUtil.instance.getSatelliteService().getById(anomalyAnalyzeTask.getSatelliteId());
            log.info("{} 加入【遥测参数异常分析队列】_{}==>> {}~{}", satellite.getCnName(), anomalyAnalyzeTask.getId(), anomalyAnalyzeTask.getStartTime(), anomalyAnalyzeTask.getEndTime());
        } else {
            log.error("未找到【异常分析】数据！！！！！！！！！");
        }
    }

    @Override
    public void run() {
//        TaskProcessStatusEnum success = TaskProcessStatusEnum.SUCCESS;
//        try {
//            startHandle();
//        } catch (Exception e) {
//            success = TaskProcessStatusEnum.FAILURE;
//        }
//        endHandle(success);
    }

    private void endHandle(TaskProcessStatusEnum success) {
        anomalyAnalyzeTask.setHandleDesc(String.format("本次任务共推荐 %s 个参数规则的匹配算法，其中新增 %s 个，更新 %s 个", addCount.get() + updateCount.get(), addCount.get(), updateCount.get()));
        anomalyAnalyzeTask.setHandleEndTime(LocalDateTime.now());
        anomalyAnalyzeTask.setHandleStatus(success);

        ServiceUtil.instance.getAnomalyAnalyzeTaskService().updateById(anomalyAnalyzeTask);
    }

    private void startHandle() {
//        //先找到当前星下参数类型未【ParamTypeEnum】
//        List<BParam> paramLists = ServiceUtil.instance.getParamService().lambdaQuery()
//                .select(BParam::getId, BParam::getParaCode, BParam::getPkgId)
//                .eq(BParam::getSatelliteId, satellite.getId())
//                .eq(BParam::getParamType, ParamTypeEnum.NUMERIC)
//                .list();
//
//        anomalyAnalyzeTask.setParamCount(paramLists.size());
//        if(CollectionUtil.isEmpty(paramLists)){
//            return;
//        }
//        Map<Long, List<BParam>> paramGroupMap = paramLists.stream().collect(Collectors.groupingBy(BParam::getPkgId));
//
//        String requestUrl = ServiceUtil.instance.getEnumerateService().getByLabel("ANALYSIS_HUB_URL").getValue();
//        Map<Long, AiWatchRuleNotifyConfig> defAiNotifyMap = JacksonUtil.jsonToMap(ServiceUtil.instance.getEnumerateService().getByLabel("WATCH_RULE_NOTIFY_CONFIG").getValue(), Long.class, AiWatchRuleNotifyConfig.class);
//        AiWatchRuleNotifyConfig aiWatchRuleNotifyConfig = defAiNotifyMap.get(satellite.getId());
//        if (ObjectUtil.isNull(aiWatchRuleNotifyConfig)) {
//            aiWatchRuleNotifyConfig = defAiNotifyMap.get(SatSystemGlobalConstant.SYS_SATELLITE_ID);
//        }
//
//        WatchRuleHandleConfigDTO watchRuleHandleConfigDTO = new WatchRuleHandleConfigDTO();
//
//        AiWatchRuleNotifyConfig finalAiWatchRuleNotifyConfig = aiWatchRuleNotifyConfig;
//
//        paramGroupMap.forEach((pkgId, paramList) -> {
//            try {
//                final List<BWatchRule> saveWatchRuleList = new ArrayList<>();
//                List<Long> paramIds = paramList.stream().map(BParam::getId).toList();
//                QueryParamDataDTO queryParamDataDTO = QueryParamDataDTO.makeQuery(paramIds, anomalyAnalyzeTask.getStartTime(), anomalyAnalyzeTask.getEndTime());
//                List<AnomalyAnalyzeParamVo> paramDataList = ServiceUtil.instance.getSatTelemetryStatisticsFeignService().paramList(queryParamDataDTO).getInfo();
//                if (CollectionUtil.isNotEmpty(paramDataList)) {
//                    String retInfo = SatHttpUtil.executePostJson(requestUrl + "anomaly/analyze", paramDataList);
//                    if (StrUtil.isNotBlank(retInfo)) {
//                        Map<Long, AnomalyResult> retMap = JacksonUtil.jsonToMap(retInfo, Long.class, AnomalyResult.class);
//                        List<BWatchRule> watchRuleList = ServiceUtil.instance.getWatchRuleService().lambdaQuery()
//                                .eq(BWatchRule::getSatelliteId, anomalyAnalyzeTask.getSatelliteId())
//                                .eq(BWatchRule::getType, WatchTypeEnum.TELEMETRY_PARAM)
//                                .in(BWatchRule::getTypeId, paramIds).list();
//                        //找对应的参数规则，需要审批通过的
//                        Map<Long, List<BWatchRule>> watchRuleMap = watchRuleList.stream().collect(Collectors.groupingBy(BWatchRule::getTypeId));
//                        paramList.stream().filter(param -> retMap.containsKey(param.getId())).forEach(param -> {
//                            Long paramId = param.getId();
//                            AnomalyResult anomalyResultEty = retMap.get(paramId);
//                            if(anomalyResultEty.getNormalRange().isException()){
//                               return;
//                            }
//                            anomalyResultEty.setStartTime(anomalyAnalyzeTask.getStartTime());
//                            anomalyResultEty.setEndTime(anomalyAnalyzeTask.getEndTime());
//                            anomalyAnalyzeTask.setHandleCount(anomalyAnalyzeTask.getHandleCount() + 1);
//                            String anomalyResult = JacksonUtil.toJsonString(anomalyResultEty);
//                            LocalDateTime anomalyResultTime = LocalDateTime.now();
//                            List<BWatchRule> watchRules = watchRuleMap.get(paramId);
//                            if (CollectionUtil.isNotEmpty(watchRules)) {
//                                //过滤1： 表达式为空，说明为未使用的AI生成的推荐规则
//                                //过滤2： 原表达式为单参
//                                //过滤3： 阈值范围存在差异
//                                watchRules.stream().filter(watchRule -> StrUtil.isBlank(watchRule.getFormula())
//                                        || RegexUtil.getSnowflakeIds(watchRule.getFormula()).size() == 1
//                                        || (StrUtil.isNotBlank(watchRule.getAnomalyResult()) && !anomalyResultEty.getNormalRange().equals(JacksonUtil.parseObject(watchRule.getAnomalyResult(), AnomalyResult.class).getNormalRange()))
//                                ).forEach(watchRule -> {
//                                    watchRule.setHandleFlag(0);
//                                    watchRule.setAnomalyResult(anomalyResult);
//                                    watchRule.setAnomalyResultTime(anomalyResultTime);
//                                    saveWatchRuleList.add(watchRule);
//                                    updateCount.incrementAndGet();
//                                });
//                            } else {
//                                InstructionApplyInfoDTO applyInfoDTO = new InstructionApplyInfoDTO(finalAiWatchRuleNotifyConfig.getApplyUserId(), ApplyStatus.APPLY),
//                                        verifyInfoDTO = new InstructionApplyInfoDTO(finalAiWatchRuleNotifyConfig.getVerifyUserId(), ApplyStatus.VERIFY);
//                                watchRuleHandleConfigDTO.setDingHandleConfig(new DingHandleConfigDTO(finalAiWatchRuleNotifyConfig.getPersonList()));
//                                BWatchRule addWatchRule = BWatchRule.builder()
//                                        .id(IdUtil.getSnowflakeNextId())
//                                        .type(WatchTypeEnum.TELEMETRY_PARAM)
//                                        .typeId(paramId)
//                                        .source(1)
//                                        .satelliteId(anomalyAnalyzeTask.getSatelliteId())
//                                        .target(WatchTargetEnum.TELEMETRY_PARAM)
//                                        .ruleTitle(ServiceUtil.instance.getParamMap().get(paramId).showCode() + ": 异常判断")
//                                        .formulaResult(Boolean.TRUE)
//                                        .anomalyResult(anomalyResult)
//                                        .anomalyResultTime(anomalyResultTime)
//                                        .successHandleConfig(JacksonUtil.toJsonString(watchRuleHandleConfigDTO))
//                                        .versionId(IdUtil.getSnowflakeNextId())
//                                        .applyStatus(ApplyStatus.UN_COMMIT)
//                                        .applyInfo(JacksonUtil.toJsonString(List.of(applyInfoDTO)))
//                                        .verifyInfo(JacksonUtil.toJsonString(List.of(verifyInfoDTO)))
//                                        .handleFlag(0)
//                                        .validCount(3)
//                                        .build();
//                                saveWatchRuleList.add(addWatchRule);
//                                addCount.incrementAndGet();
//                            }
//                        });
//                    }
//                    if (CollectionUtil.isNotEmpty(saveWatchRuleList)) {
//                        ServiceUtil.instance.getWatchRuleService().saveOrUpdateBatch(saveWatchRuleList);
//                    }
//                }
//            } catch (Exception e) {
//                log.error("微服务调用异常");
//            }
//        });
    }

}
