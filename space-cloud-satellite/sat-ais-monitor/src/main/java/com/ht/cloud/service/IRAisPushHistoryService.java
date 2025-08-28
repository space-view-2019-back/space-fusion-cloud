package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.data.AisHistoryPushDto;
import com.ht.cloud.model.dto.push.AisPushTotalDetailDto;
import com.ht.cloud.model.dto.push.AisPushTotalDto;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.vo.total.ShipReceiveTotalVo;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
public interface IRAisPushHistoryService extends IService<RAisPushHistory> {

    ShipReceiveTotalVo cxwTotal(AisPushTotalDto totalDto);

    ShipReceiveTotalVo cxwTotalDetail(AisPushTotalDetailDto totalDto);

    void push(AisHistoryPushDto pushDto);

    void pushExceptionData();
}
