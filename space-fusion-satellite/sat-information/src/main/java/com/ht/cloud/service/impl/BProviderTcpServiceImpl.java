package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProviderTcpMapper;
import com.ht.cloud.model.dto.tcp.QueryTcpListDTO;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.service.IBProviderTcpService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.vo.tcp.ProviderTcpVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-05-24
 */
@Service
public class BProviderTcpServiceImpl extends ServiceImpl<BProviderTcpMapper, BProviderTcp>
        implements IBProviderTcpService {

    @Autowired
    private BProviderTcpMapper providerTcpMapper;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * @return
     */
    @Override
    public List<BProviderTcp> runNettyList() {
        return providerTcpMapper.queryProviderTcp(null, null, null, ServiceUtil.instance.isTest());
    }

    @Override
    public BProviderTcp getProviderTcp(Long providerId, Long satelliteId, ProviderTcpTypeEnum type) {
        List<BProviderTcp> list = providerTcpMapper.queryProviderTcp(providerId, satelliteId, type, ServiceUtil.instance.isTest());
        if (CollectionUtil.isNotEmpty(list)) {
            return list.getFirst();
        }
        return null;
    }

    @Override
    public List<ProviderTcpVo> queryTcpSatellite(QueryTcpListDTO queryTcpListDTO) {
        return providerTcpMapper.queryTcpSatellite(queryTcpListDTO);
    }

}
