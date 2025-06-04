package com.ht.cloud.model.dto.rag;

import com.ht.cloud.forest.ragflow.model.SessionManagementResponse;
import com.ht.cloud.model.entity.BRagUserChatAssistantSessionHistory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatSessionDTO {
    /**
     * 聊天助手ID
     */
    private String chat_id;

    /**
     * 会话ID
     */
    private String id;

    /**
     * 会话名称
     */
    private String name;

    /**
     * 会话消息列表List
     */
    private List<BRagUserChatAssistantSessionHistory> messagesList;

    /**
     * 创建时间（Unix时间戳）
     */
    private Long create_time;

    /**
     * 创建日期（格式化字符串）
     */
    private String create_date;

    /**
     * 更新时间（Unix时间戳）
     */
    private Long update_time;

    /**
     * 更新日期（格式化字符串）
     */
    private String update_date;

    /**
     * 用户ID（可选）
     */
    private String user_id;
}
