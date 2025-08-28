package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RUserSubscribeGroupMapper;
import com.ht.cloud.model.entity.RUserSubscribeGroup;
import com.ht.cloud.service.IRUserSubscribeGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-08-30
 */
@Service
public class RUserSubscribeGroupServiceImpl extends ServiceImpl<RUserSubscribeGroupMapper, RUserSubscribeGroup> implements IRUserSubscribeGroupService {
    @Autowired
    private RUserSubscribeGroupMapper userSubscribeGroupMapper;

    @Override
    public void removeInvalidGroup(Long userId) {
        userSubscribeGroupMapper.removeInvalidGroup(userId);
    }
}
