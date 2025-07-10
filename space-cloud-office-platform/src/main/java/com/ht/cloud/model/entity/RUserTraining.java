package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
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
 * @since 2025-07-07
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_user_training")
public class RUserTraining implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 培训ID
     */
    private Long trainingId;

    /**
     * 培训状态（0 进行中 1已完成）
     */
    private Integer status;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt ;

    public RUserTraining(Long userId, Long trainingId, Long createdBy) {
        this.userId = userId;
        this.trainingId = trainingId;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
        this.id = IdUtil.getSnowflakeNextId();
    }
}
