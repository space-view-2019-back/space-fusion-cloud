package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProviderTcpMapper;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.service.IBProviderTcpService;
import com.ht.cloud.utils.ServiceUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    @Override
    public List<BProviderTcp> queryProviderTcp(ProviderTcpTypeEnum type, Boolean isServer) {
        return lambdaQuery().eq(BProviderTcp::getType,type)
                .eq(BProviderTcp::getIsServer,isServer)
                .eq(BProviderTcp::getIsTest,ServiceUtil.instance.isTest())
                .list();
    }

}
