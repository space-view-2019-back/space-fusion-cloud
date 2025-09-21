package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.entity.BTelemetryPlan;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-07-16
 */
public interface IBProviderServiceNotifyService extends IService<BProviderServiceNotify> {

    void pushPlanServiceNotify(BTelemetryPlan plan);

    void pushPlanServiceNotify(BDataTransmissionTask dataTransmissionTask);

}
