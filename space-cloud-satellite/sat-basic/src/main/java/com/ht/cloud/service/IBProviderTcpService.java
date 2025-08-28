package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BProviderTcp;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-16
 */
public interface IBProviderTcpService extends IService<BProviderTcp> {

    List<BProviderTcp> queryTestFalse(Long providerId);

    List<BProviderTcp> queryTestTrue(Long providerId);

}
