package com.ht.cloud.service.impl;

import com.ht.cloud.model.entity.RRagUserChatAssistantSession;
import com.ht.cloud.dao.mapper.RRagUserChatAssistantSessionMapper;
import com.ht.cloud.service.IRRagUserChatAssistantSessionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-16
 */
@Service
public class RRagUserChatAssistantSessionServiceImpl extends ServiceImpl<RRagUserChatAssistantSessionMapper, RRagUserChatAssistantSession> implements IRRagUserChatAssistantSessionService {

    @Override
    public boolean deleteByChatOutIdAndSessionOutIds(String chatOutId, List<String> sessionOutIds) {
        this.lambdaUpdate().eq(RRagUserChatAssistantSession::getChatOutId, chatOutId)
                .in(RRagUserChatAssistantSession::getSessionOutId, sessionOutIds)
                .set(RRagUserChatAssistantSession::getIdDelete, true).update();
        return true;
    }
}
