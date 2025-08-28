package com.ht.cloud.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.RUserSubscribeBO;
import com.ht.cloud.model.dto.subscr.QueryUserMessageDTO;
import com.ht.cloud.model.dto.subscr.QueryUserScreenMessageDTO;
import com.ht.cloud.model.entity.RUserMessage;
import com.ht.cloud.model.entity.RUserSubscribeMessage;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-29
 */
public interface IRUserSubscribeMessageService extends IService<RUserSubscribeMessage> {
    IPage<RUserSubscribeBO> queryUnReadMessage(Page<RUserSubscribeBO> page, Long userId);

    List<RUserSubscribeMessage> queryUserUnreadMessage(Long userId);

    List<RUserMessage> getUserMessage(QueryUserMessageDTO query);

    List<RUserMessage> getUserScreenMessage(QueryUserScreenMessageDTO query);
}
