package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.TelemetryReceiveBO;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.vo.NettyMessage;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-11-12
 */
public interface IBDataTransmissionTaskService extends IService<BDataTransmissionTask> {

    void receiveStart(TelemetryReceiveBO receiveInfo, BStation receiveStation, NettyMessage msg);

    void receiveEnd(TelemetryReceiveBO receiveInfo, BStation receiveStation);
}
