package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
     * 课程内容ID
     */
    private Long courseContentId;


    /**
     * 学习状态 0 - 学习中 | 1 - 学习结束
     */
    private UserCourseStatusEnum status;

    /**
     * 培训ID
     */
    private Long trainingId;

    /**
     *  r_user_course 的ID
     */
    private Long userCourseId;


    /**
     * 课程： b_course 的ID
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
     * 原课程信息
     */
    @TableField(exist = false)
    private RCourseContent courseContent;

    public RUserCourseContent(Long userId, Long courseContentId, Long userCourseId, Long courseId,Long trainingId) {
        this.userId = userId;
        this.courseContentId = courseContentId;
        this.userCourseId = userCourseId;
        this.courseId = courseId;

        this.createdAt = LocalDateTime.now();
        this.accumulatedSeconds = 0;
        this.lastPositionSeconds = 0;
        this.status = UserCourseStatusEnum.ING;
        this.trainingId = trainingId;
    }

    public RUserCourseContent(Long userId, Long courseContentId,Long courseId) {
        this.userId = userId;
        this.courseContentId = courseContentId;
        this.id = IdUtil.getSnowflakeNextId();

        this.courseId = courseId;
        this.createdAt = LocalDateTime.now();
        this.accumulatedSeconds = 0;
        this.lastPositionSeconds = 0;
        this.status = UserCourseStatusEnum.ING;
    }

    public void addStudySec() {
        addAccStudySec();
        lastPositionSeconds += 1;
        if(lastPositionSeconds >= courseContent.getDurationSeconds()){
//            if(accumulatedSeconds >= courseContent.getRequiredViewSeconds()){
                status = UserCourseStatusEnum.END;
                updatedAt  = LocalDateTime.now();
//            }
        }
    }

    public void addAccStudySec() {
        accumulatedSeconds += 1;
    }
}
