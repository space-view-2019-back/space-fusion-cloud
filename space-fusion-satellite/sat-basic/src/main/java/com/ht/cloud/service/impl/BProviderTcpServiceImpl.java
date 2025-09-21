package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProviderTcpMapper;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.service.IBProviderTcpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-16
 */
@Service
public class BProviderTcpServiceImpl extends ServiceImpl<BProviderTcpMapper, BProviderTcp> implements IBProviderTcpService {
    @Autowired
    private BProviderTcpMapper providerTcpMapper;

    @Override
    public List<BProviderTcp> queryTestFalse(Long providerId) {
        return providerTcpMapper.queryTestFalse(providerId);
    }

    @Override
    public List<BProviderTcp> queryTestTrue(Long providerId) {
        return providerTcpMapper.queryTestTrue(providerId);
    }
}
