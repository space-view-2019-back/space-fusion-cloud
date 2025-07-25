package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.socket.CourseStudySocketSubscribeDTO;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-07-02
 */
public interface IRUserCourseService extends IService<RUserCourse> {
    /**
     * 获取用户的课程消息
     * @return
     */
    RUserCourse getAssignCourse(CourseStudySocketSubscribeDTO subscribeDTO, Long courseId);

}
