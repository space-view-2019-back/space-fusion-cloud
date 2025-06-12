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

    private Long examTaskId;

    private Integer notifyType;

    private LocalDateTime notifyTime;

    private Integer status;

    private Integer notifyChannel;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Long retryCount;
}
