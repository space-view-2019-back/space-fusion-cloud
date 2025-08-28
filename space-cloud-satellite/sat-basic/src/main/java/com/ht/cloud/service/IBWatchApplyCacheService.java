package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.watch.QueryApplyCenterWatchDTO;
import com.ht.cloud.model.entity.BWatchApplyCache;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-12-12
 */
public interface IBWatchApplyCacheService extends IService<BWatchApplyCache> {

    Page<BWatchApplyCache> applyCenter(QueryApplyCenterWatchDTO query);

    BWatchApplyCache getEditData(Long versionId);
}
