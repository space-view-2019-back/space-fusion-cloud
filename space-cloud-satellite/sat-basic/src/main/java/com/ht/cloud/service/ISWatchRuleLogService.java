package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.watch.QueryApplyCenterWatchDTO;
import com.ht.cloud.model.entity.SWatchRuleLog;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-11-20
 */
public interface ISWatchRuleLogService extends IService<SWatchRuleLog> {

    Page<SWatchRuleLog> applyCenter(QueryApplyCenterWatchDTO query);
}
