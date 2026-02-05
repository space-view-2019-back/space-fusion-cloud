package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.googlecode.aviator.AviatorEvaluator;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.dao.mapper.BWatchRuleMapper;
import com.ht.cloud.model.bo.HandleWatchRule;
import com.ht.cloud.model.bo.watch.ResetWatchRule;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.vo.ParamHealthCheckResult;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBWatchRuleService;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-11-20
 */
@Slf4j
@Service
public class BWatchRuleServiceImpl extends ServiceImpl<BWatchRuleMapper, BWatchRule> implements IBWatchRuleService {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private BWatchRuleMapper watchRuleMapper;

    @Override
    public void initParamWatchRule() {
        clearParamWatchRule(SatSystemGlobalConstant.SYS_USER_ID);
        initParamWatchRule(SatSystemGlobalConstant.SYS_USER_ID, null);
    }

    @Override
    public void clearParamWatchRule(Long userId) {
        CacheManager.clearWatchFormula(userId);
        CacheManager.clearParamFormula(userId);
        CacheManager.clearPreParamDataCache(userId);
        CacheManager.clearCurrentParamData(userId);
        CacheManager.clearParamErrorMessage(userId);
        CacheManager.clearFormulaValidCount(userId);
    }

    @Override
    public void initParamWatchRule(Long userId, List<Long> dataIdList) {
        Map<Long, BSatellite> satelliteMap = satelliteService.lambdaQuery()
                .eq(BSatellite::getStatus, Boolean.TRUE).list()
                .stream().collect(Collectors.toMap(BSatellite::getId, sat -> sat));
        log.info("开始初始化参数规则,目前先做 【遥测参数判读规则】");
        List<BWatchRule> applyWatchRuleList = watchRuleMapper.loadWatchRule(dataIdList);
        applyWatchRuleList.stream().filter(item -> satelliteMap.containsKey(item.getSatelliteId())).collect(Collectors.groupingBy(BWatchRule::getSatelliteId)).forEach((satId, watchRuleList) -> {
            BSatellite satellite = satelliteMap.get(satId);
            watchRuleList.forEach(watchRule -> {
                // 表达式转换映射，并设置关联
                HandleWatchRule handleWatchRule = HandleWatchRule.transHandle(watchRule);
                List<Long> paramIdList = RegexUtil.getSnowflakeIds(watchRule.getFormula()).stream().map(item -> Long.valueOf(item)).collect(Collectors.toList());
                handleWatchRule.setJoinParamIdList(paramIdList);
                // 与参数进行绑定
                paramIdList.forEach(paramId -> {
                    BParam param = CacheManager.getBParam(paramId);
                    if (ObjectUtil.isNull(param)) {
                        log.error(" 表达式异常 {}", watchRule.getId());
                        return;
                    }
                    CacheManager.putParamFormula(userId, paramId, handleWatchRule);
                    handleWatchRule.setCodeFormula(watchRule.getChineseFormula());
                    String tarParam = String.format("%s", param.getId());
                    handleWatchRule.setFormula(handleWatchRule.getFormula().replaceAll(tarParam, tarParam + "," + userId));
                });
                /*表达式缓存，用于刷新缓存*/
                CacheManager.putWatchFormula(userId, watchRule.getId(), handleWatchRule.getFormula());
            });
            log.info("加载{}参数规则 {} 个", satellite.getCnName(), watchRuleList.size());
        });
    }

    @Override
    public void resetCache(ResetWatchRule resetWatchRule) {
        // 清除旧的关联关系
        resetWatchRule.getRuleIds().forEach(ruleId -> {
            String oldFormula = CacheManager.getWatchFormula(SatSystemGlobalConstant.SYS_USER_ID, ruleId);
            if (StrUtil.isNotBlank(oldFormula)) {
                List<Long> paramIdList = RegexUtil.getSnowflakeIds(oldFormula).stream().map(item -> Long.valueOf(item)).collect(Collectors.toList());
                paramIdList.forEach(paramId -> {
                    CacheManager.removeParamFormula(SatSystemGlobalConstant.SYS_USER_ID, paramId, oldFormula);
                });
            }
        });
        // 增加新增的规则
        initParamWatchRule(SatSystemGlobalConstant.SYS_USER_ID, resetWatchRule.getRuleIds());
    }

    @Override
    public ParamHealthCheckResult healthCheck(Long userId, BParamData paramData) {
        List<HandleWatchRule> watchRuleList = CacheManager.getParamFormula(userId, paramData.getParamId());
        if (CollectionUtil.isEmpty(watchRuleList)) {
            return ParamHealthCheckResult.empty();
        }
        ParamHealthCheckResult result = new ParamHealthCheckResult(paramData.getParamId());
        watchRuleList.forEach(rule -> {
            Object executeObj = AviatorEvaluator.execute(rule.getFormula());
//            log.info("【{}】预期执行结果 {} ,当前结果 {} ", rule.getRuleTitle(), rule.getFormulaResult(), executeObj);
            boolean executeResult = false;
            if (executeObj instanceof Boolean) {
                executeResult = (executeObj).equals(rule.getFormulaResult());
            }
            // 与预期一致，触发配置信息
            if (executeResult) {
                Integer validCount = CacheManager.getFormulaValidCount(userId, rule.getId());
//                log.info("【{}】预期判读次数 {} ,当前判读次数 {} ", rule.getRuleTitle(), rule.getValidCount(), validCount);
                if (validCount.equals(rule.getValidCount())) {
//                    log.error("=====错误触发===== ");
                    switch (rule.getType()) {
                        case TELEMETRY_PARAM -> {
                            result.addCheckDetail(rule);
                        }
                        default -> {
                            log.error("暂不支持 {} ", rule.getType().getDesc());
                        }
                    }
                    CacheManager.clearFormulaValidCount(userId, rule.getId());
                }
            } else {
                // 不连续直接重置
                CacheManager.clearFormulaValidCount(userId, rule.getId());
            }
        });
        return result;
    }

}
