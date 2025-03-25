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
@TableName("b_feedback")
public class BFeedback implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 标签
     */
    private String tags;

    /**
     * 反馈内容
     */
    private String content;

    /**
     * 资源ID
     */
    private Long resourceId;

    /**
     * 状态
     */
    private FeedbackStatusEnum status;

    /**
     * 更新人
     */
    private Long updateAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 处理人列表 Json
     */
    private String handleUsers;

    /**
     * 图片列表 img标签
     */
    private String images;

    @TableField(exist = false)
    private UserBasicInfoVo userBasicInfoVo;

    public BFeedback(String title, String tags, String content, Long resourceId, Long updateAt) {
        this.title = title;
        this.tags = tags;
        this.content = content;
        this.resourceId = resourceId;
        this.status = FeedbackStatusEnum.OPEN;
        this.updateAt = updateAt;
        this.updateTime = LocalDateTime.now();

    }

    public RFeedbackLog makeLog() {
        return new RFeedbackLog(id, updateAt, updateTime, status);
    }

}
