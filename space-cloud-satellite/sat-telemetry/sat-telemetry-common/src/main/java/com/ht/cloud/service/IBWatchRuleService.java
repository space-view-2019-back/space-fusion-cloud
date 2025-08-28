package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.watch.ResetWatchRule;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.vo.ParamHealthCheckResult;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-11-20
 */

public interface IBWatchRuleService extends IService<BWatchRule> {

    void initParamWatchRule();

    ParamHealthCheckResult healthCheck(Long userId, BParamData paramData);

    /**
     * 清空历史参数规则缓存，及统计信息
     */
    void clearParamWatchRule(Long userId);

    void initParamWatchRule(Long userId, List<Long> dataIdList);

    void resetCache(ResetWatchRule resetWatchRule);
}
