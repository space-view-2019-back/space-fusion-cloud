package com.ht.cloud.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.UserCourseStatusEnum;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-07-02
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_user_course")
public class RUserCourse implements Serializable {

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
     * 课程ID
     */
    private Long trainingId;

    /**
     * 学习状态 0 学习中  1 学习结束
     */
    private UserCourseStatusEnum status;


    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt ;

    /**
     * 课程ID
     */
    private Long  courseId;

    public RUserCourse(Long userId, Long courseId,Long trainingId) {
        this.id = IdUtil.getSnowflakeNextId();
        this.userId = userId;
        this.courseId = courseId;
        this.trainingId = trainingId;
        this.createdAt = LocalDateTime.now();
        this.status = UserCourseStatusEnum.ING;
    }
}
