package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-05-26
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_rag_user_chat_assistant_session_history")
public class BRagUserChatAssistantSessionHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 添加人
     */
    private Long createUserId;

    /**
     * 添加时间
     */
    private LocalDateTime createTime;

    /**
     * 外部chat_id
     */
    private String chatOutId;

    /**
     * 外部session_id
     */
    private String sessionOutId;

    /**
     * 外部对话id
     */
    private String askQuestionOutId;

    /**
     * 对话json
     */
    private String answerJson;

    /**
     * 问题内容
     */
    private String questionContent;
}
