package com.ht.cloud.model.vo.course;

import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.BCourse;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayCourseVO {

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     *  课程标题
     */
    private String courseTitle;

    /**
     *  课程学习状态 0 - 进行中 1 - 已结束
     */
    private UserCourseStatusEnum courseStatus = UserCourseStatusEnum.ING;

    /**
     * 课程内容列表
     */
    private List<PlayCourseContentVO> courseContents;

    public PlayCourseVO(BCourse course) {
        this.courseId = course.getId();
        this.courseTitle = course.getTitle();
    }
}
