package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.watch.QueryApplyCenterWatchDTO;
import com.ht.cloud.model.entity.SWatchRuleLog;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-11-20
 */
public interface SWatchRuleLogMapper extends BaseMapper<SWatchRuleLog> {

    Page<SWatchRuleLog> myApplyList(QueryApplyCenterWatchDTO query);
}
