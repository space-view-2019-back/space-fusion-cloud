package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.RuleTypeConstant;
import com.ht.cloud.model.entity.BInstructionRule;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.service.InstructionValidateService;
import com.ht.cloud.utils.ParamValidateUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class InstructionValidateServiceImpl implements InstructionValidateService {

    @Autowired
    private IRedisService redisService;


    /**
     * @param telemetryPlanId 圈次ID
     * @param paramData       参数值，模加用
     * @param instructionRule 指令发送规则
     * @return
     */
    @Override
    public boolean validateParamInfo(Long telemetryPlanId, BParamData paramData, BParam param, BInstructionRule instructionRule) {
        String ruleDesc = instructionRule.getRuleDesc();
        switch (instructionRule.getRuleType()) {
            case RuleTypeConstant.DESC_NORMAL:// 判断正常值
                paramData = getParamData(telemetryPlanId, param.getId());
                return validateNormalStatus(paramData, ruleDesc);
            case RuleTypeConstant.MODULAR_ADDITION: // 模加
                return validateModularAddition(telemetryPlanId, paramData, ruleDesc);
            case RuleTypeConstant.EXPRESSION_CALC: // 表达式计算
                return validateEvalExpression(telemetryPlanId, instructionRule);
            default:
                break;
        }
        return false;
    }


    /**
     * 判断正常值
     *
     * @param paramData 源码值 参数对象
     * @param ruleDesc  待解析的规则描述
     * @return 校验正确，返回描述，校验失败 返回null
     */
    private boolean validateNormalStatus(BParamData paramData, String ruleDesc) {
        if (ObjectUtil.isNull(paramData)) {
            return false;
        }
        boolean success = ParamValidateUtil.validateNormalStatus(paramData.getParamValue().longValue(), ruleDesc.split(","));
        if (!success) {
            log.error("判断正常值 出现错误。。。{}==>>{}", paramData.getParamValue(), ruleDesc);
        }
        return success;
    }


    /**
     * 判断模加
     *
     * @param telemetryPlanId 圈次ID
     * @param paramData       源码值
     * @param ruleDesc        待解析的规则描述
     * @return 校验正确，返回描述，校验失败 返回null
     */
    private boolean validateModularAddition(Long telemetryPlanId, BParamData paramData, String ruleDesc) {
        String[] split = ruleDesc.split(",");
        Double newParaValue = getParamData(telemetryPlanId, paramData.getParamId()).getParamValue();
        boolean success = ParamValidateUtil.validateModularAddition(paramData.getParamValue().longValue(), newParaValue.longValue(), Long.valueOf(split[0]), Long.valueOf(split[2]));
        if (!success) {
            log.error("模加【{}】异常。。。{}+{}==>>{}", split[2], split[0], paramData.getParamValue(), newParaValue);
        }
        return success;
    }


    public boolean validateEvalExpression(Long telemetryPlanId, BInstructionRule instructionRule) {
        String ruleDesc = instructionRule.getRuleDesc();
        // 没有配置表达式
        if (StringUtils.isEmpty(ruleDesc)) {
            return false;
        }
        List<String> paramIdArr = RegexUtil.getSnowflakeIds(ruleDesc);
        // 正常ID值替换
        for (String parId : paramIdArr) {
            Long paramId = Long.valueOf(parId);
            String val = "0";
            BParamData data = getParamData(telemetryPlanId, paramId);
            if (ObjectUtil.isNotNull(data)) {
                val = data.getParamValue().toString();
            }
            ruleDesc = ruleDesc.replace(parId, val);
        }
        Boolean result = ParamValidateUtil.validateBoolean(ruleDesc);
        /*与预期结果一致*/
        if (instructionRule.getExpectResult().equals(result)) {
            log.info("表达式计算正确 {}", ruleDesc);
            return true;
        }
        return false;
    }

    /**
     * 获取缓存最新的paramData
     *
     * @param paramId
     * @return
     */
    @Override
    public BParamData getParamData(Long telemetryPlanId, Long paramId) {
        Object preParamData = redisService.hGet(RedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, paramId.toString());
        if (preParamData == null) {
            return null;
        }
        BParamData historyParamData = JacksonUtil.parseObject(preParamData.toString(), BParamData.class);
        if (historyParamData == null) {
            return null;
        }
        /*历史圈次和当前圈次不一致，直接返回空*/
        if (!telemetryPlanId.equals(historyParamData.getTaskId())) {
            return null;
        }
        return historyParamData;
    }

    /**
     * 根据参数ID查找BParam
     *
     * @param paramId 参数ID
     * @return
     */
    @Override
    public BParam getParamByCache(Long paramId) {
        if (null != paramId) {
            Object paramObj = ServiceUtil.instance.getParamCache().get(paramId.toString());
            if (ObjectUtils.isEmpty(paramObj)) {
                log.error("查找param失败，id为{}", paramId);
                return null;
            }
            return JacksonUtil.parseObject(paramObj.toString(), BParam.class);
        }
        return null;
    }

    @Override
    public BParamData getParamData(Long telemetryPlanId, BParam param) {
        Object preParamData = redisService.hGet(RedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, param.getId().toString());
        if (preParamData == null) {
            return null;
        }
        BParamData historyParamData = JacksonUtil.parseObject(preParamData.toString(), BParamData.class);
        if (historyParamData == null) {
            return null;
        }
        /*历史圈次和当前圈次不一致，直接返回空*/
        if (!telemetryPlanId.equals(historyParamData.getTaskId())) {
            return null;
        }
        return getParamData(telemetryPlanId, param.getId());
    }

}
