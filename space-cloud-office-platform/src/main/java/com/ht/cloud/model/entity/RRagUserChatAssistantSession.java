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
 * @since 2025-05-16
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_rag_user_chat_assistant_session")
public class RRagUserChatAssistantSession implements Serializable {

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
     * 更新人
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 外部chat_id
     */
    private String chatOutId;

    /**
     * 外部session_id
     */
    private String sessionOutId;

    /**
     * 内部chat_assistant_id
     */
    private Long chatAssistantId;

    /**
     * 是否删除
     */
    private Boolean idDelete;
}
