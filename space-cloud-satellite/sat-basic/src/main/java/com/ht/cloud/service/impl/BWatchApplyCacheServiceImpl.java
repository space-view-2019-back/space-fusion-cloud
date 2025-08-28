package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BWatchApplyCacheMapper;
import com.ht.cloud.model.dto.watch.QueryApplyCenterWatchDTO;
import com.ht.cloud.model.entity.BWatchApplyCache;
import com.ht.cloud.model.enums.ApplyStatus;
import com.ht.cloud.service.IBWatchApplyCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-12-12
 */
@Service
public class BWatchApplyCacheServiceImpl extends ServiceImpl<BWatchApplyCacheMapper, BWatchApplyCache> implements IBWatchApplyCacheService {

    @Autowired
    private BWatchApplyCacheMapper watchApplyCacheMapper;

    @Override
    public Page<BWatchApplyCache> applyCenter(QueryApplyCenterWatchDTO query) {

        Page<BWatchApplyCache> applyCachePage = watchApplyCacheMapper.applyCenter(query);
        if (CollectionUtil.isNotEmpty(applyCachePage.getRecords())) {
            applyCachePage.getRecords().forEach(item -> item.initApplyInfo());
        }

        return applyCachePage;
    }

    @Override
    public BWatchApplyCache getEditData(Long versionId) {
        return lambdaQuery().eq(BWatchApplyCache::getVersionId, versionId)
                .notIn(BWatchApplyCache::getApplyStatus, Arrays.asList(ApplyStatus.VERIFY, ApplyStatus.APPLY))
                .one();
    }
}
