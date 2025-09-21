package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.watch.QueryApplyCenterWatchDTO;
import com.ht.cloud.model.entity.BWatchApplyCache;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-12-12
 */
public interface BWatchApplyCacheMapper extends BaseMapper<BWatchApplyCache> {

    Page<BWatchApplyCache> applyCenter(QueryApplyCenterWatchDTO query);
}
