package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.ExamTaskNotifyChannelEnum;
import com.ht.cloud.enums.ExamTaskNotifyStatusEnum;
import com.ht.cloud.enums.ExamTaskNotifyTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-06-12
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_exam_task_notify")
public class BExamTaskNotify implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考试任务id
     */
    private Long examTaskId;

    /**
     * 通知类型
     */
    private ExamTaskNotifyTypeEnum notifyType;

    /**
     * 通知时间
     */
    private LocalDateTime notifyTime;

    /**
     * 状态
     */
    private ExamTaskNotifyStatusEnum status;

    /**
     * 通知渠道
     */
    private ExamTaskNotifyChannelEnum notifyChannel;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /**
     * 重试次数
     */
    private Long retryCount;

    /**
     * 系统备注
     */
    private String systemRemark;

    /**
     * 平台应用id
     */
    private Long systemId;

    /**
     * 考试记录id，如果是结束前通知有值
     */
    private Long recordId;
}
