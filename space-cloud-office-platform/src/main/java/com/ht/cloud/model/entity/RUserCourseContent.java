package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.UserCourseStatusEnum;
import lombok.*;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-07-07
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("r_user_course_content")
public class RUserCourseContent implements Serializable {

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
     * 学习状态 0 - 学习中 | 1 - 学习结束
     */
    private UserCourseStatusEnum status;

    /**
     * 课程内容ID
     */
    private Long courseContentId;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 累积观看时长（秒）
     */
    private Integer accumulatedSeconds;

    /**
     * 上次观看结束的位置（秒）
     */
    private Integer lastPositionSeconds;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt ;

    /**
     * 培训与课程内容关联ID
     */
    private Long trainingCourseId;

    /**
     * 是否从培训过来
     */
    private Boolean fromTraining;

    /**
     * 培训ID
     */
    private Long trainingId;

    public RUserCourseContent(Long userId, Long courseContentId, Long trainingCourseId, Long trainingId) {
        this.userId = userId;
        this.courseContentId = courseContentId;
        this.trainingCourseId = trainingCourseId;
        this.trainingId = trainingId;

        this.createdAt = LocalDateTime.now();
        this.accumulatedSeconds = 0;
        this.lastPositionSeconds = 0;
        this.status = UserCourseStatusEnum.ING;
        this.fromTraining = true;
    }

    public RUserCourseContent(Long userId, Long courseContentId, Long trainingCourseId) {
        this.userId = userId;
        this.courseContentId = courseContentId;
        this.trainingCourseId = trainingCourseId;


        this.createdAt = LocalDateTime.now();
        this.accumulatedSeconds = 0;
        this.lastPositionSeconds = 0;
        this.status = UserCourseStatusEnum.ING;
        this.fromTraining = false;
    }
}
