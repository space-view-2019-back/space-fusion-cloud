package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-05-24
 */
public interface IBProviderTcpService extends IService<BProviderTcp> {

    List<BProviderTcp> queryProviderTcp(ProviderTcpTypeEnum type, Boolean isServer);

}
