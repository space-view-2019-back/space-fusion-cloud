package com.ht.cloud.service;

import com.ht.cloud.model.entity.RRagUserChatAssistantSession;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-05-16
 */
public interface IRRagUserChatAssistantSessionService extends IService<RRagUserChatAssistantSession> {
    /**
     * 逻辑删除数据。根据chatOutId和sessionOutId
     */
    boolean deleteByChatOutIdAndSessionOutIds(String chatOutId, List<String> sessionOutIds);
}
