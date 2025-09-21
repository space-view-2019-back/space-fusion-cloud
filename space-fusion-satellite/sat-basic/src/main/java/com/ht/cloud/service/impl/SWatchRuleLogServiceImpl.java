package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.SWatchRuleLogMapper;
import com.ht.cloud.model.dto.watch.QueryApplyCenterWatchDTO;
import com.ht.cloud.model.entity.SWatchRuleLog;
import com.ht.cloud.service.ISWatchRuleLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-11-20
 */
@Service
public class SWatchRuleLogServiceImpl extends ServiceImpl<SWatchRuleLogMapper, SWatchRuleLog> implements ISWatchRuleLogService {

    @Autowired
    private SWatchRuleLogMapper watchRuleLogMapper;


    @Override
    public Page<SWatchRuleLog> applyCenter(QueryApplyCenterWatchDTO query) {
        return watchRuleLogMapper.myApplyList(query);
    }
}
