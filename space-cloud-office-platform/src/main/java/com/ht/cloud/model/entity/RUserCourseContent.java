package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.service.IRCourseContentService;
import com.sf.core.utils.SpringUtil;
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
     * 是否来自培训
     */
    private Boolean fromTraining;

    /**
     * 培训： r_user_training 的ID
     * 课程： r_user_course 的ID
     */
    private Long userRefId;


    /**
     * 培训： b_training 的ID
     * 课程： b_course 的ID
     */
    private Long refId;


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

    public RUserCourseContent(Long userId, Long courseContentId, Long userTrainingId, Long trainingId) {
        this.userId = userId;
        this.courseContentId = courseContentId;
        this.userRefId = userTrainingId;
        this.refId = trainingId;

        this.createdAt = LocalDateTime.now();
        this.accumulatedSeconds = 0;
        this.lastPositionSeconds = 0;
        this.status = UserCourseStatusEnum.ING;
        this.fromTraining = true;
    }

    public RUserCourseContent(Long userId, Long courseContentId,Long courseId) {
        this.userId = userId;
        this.courseContentId = courseContentId;
        this.id = IdUtil.getSnowflakeNextId();

        this.refId = courseId;
        this.createdAt = LocalDateTime.now();
        this.accumulatedSeconds = 0;
        this.lastPositionSeconds = 0;
        this.status = UserCourseStatusEnum.ING;
        this.fromTraining = false;
    }

    public void addStudySec() {
        addAccStudySec();
        if(lastPositionSeconds >= courseContent.getDurationSeconds()){
            if(courseContent.getRequiredViewSeconds() >= accumulatedSeconds){
                status = UserCourseStatusEnum.END;
                updatedAt  = LocalDateTime.now();
            }
        }else {
            lastPositionSeconds += 1;
        }
    }

    public void addAccStudySec() {
        accumulatedSeconds += 1;
    }
}
