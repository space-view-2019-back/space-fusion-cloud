package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.basic.model.enums.FeedbackStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-11-01
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_feedback_log")
public class RFeedbackLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Integer id;

    /**
     * 反馈ID
     */
    private Long feedbackId;

    /**
     * 创建人
     */
    private Long createAt;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 状态
     */
    private FeedbackStatusEnum status;

    /**
     * 描述
     */
    private String description;

    @TableField(exist = false)
    private UserBasicInfoVo userBasicInfoVo;

    public RFeedbackLog(Long feedbackId, Long createAt, LocalDateTime createTime, FeedbackStatusEnum status) {
        this.feedbackId = feedbackId;
        this.createAt = createAt;
        this.createTime = createTime;
        this.status = status;
    }
}
