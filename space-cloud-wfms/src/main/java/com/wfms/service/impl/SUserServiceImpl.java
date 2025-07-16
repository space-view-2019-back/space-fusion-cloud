package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.SUserMapper;
import com.wfms.dto.user.QueryUserDTO;
import com.wfms.entity.SUser;
import com.wfms.service.ISUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-01-03
 */
@Service
public class SUserServiceImpl extends ServiceImpl<SUserMapper, SUser> implements ISUserService {

    @Autowired
    private SUserMapper userMapper;

    @Override
    public Page<SUser> listPage(QueryUserDTO query) {
        return userMapper.listPage(query);
    }

    @Override
    public Map<Long, SUser> getSelectUser(Set<Long> userIdSet) {
        return lambdaQuery().select(SUser::getId, SUser::getNickname, SUser::getTechGroup).in(CollectionUtil.isNotEmpty(userIdSet), SUser::getId, userIdSet).list().stream().collect(Collectors.toMap(item -> item.getId(), item -> item));
    }

    @Override
    public Map<Long, String> getUserMap() {
        return lambdaQuery().select(SUser::getId, SUser::getNickname).list().stream().collect(Collectors.toMap(SUser::getId, SUser::getNickname));
    }

}
