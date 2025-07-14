package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.SUserLoginLogMapper;
import com.wfms.entity.SUserLoginLog;
import com.wfms.service.ISUserLoginLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-01-28
 */
@Service
public class SUserLoginLogServiceImpl extends ServiceImpl<SUserLoginLogMapper, SUserLoginLog> implements ISUserLoginLogService {

    @Autowired
    private SUserLoginLogMapper userLoginLogMapper;

    @Override
    public Map<Long, SUserLoginLog> getLastLoginInfo(List<Long> userIds) {
        List<Long> userLoginLogList = userLoginLogMapper.getLastLoginLog(userIds);
        if (CollectionUtil.isEmpty(userLoginLogList)) {
            return new HashMap<>();
        }
        return lambdaQuery().in(SUserLoginLog::getId, userLoginLogList).list().stream().collect(Collectors.toMap(e -> e.getUserId(), e -> e));
    }
}
