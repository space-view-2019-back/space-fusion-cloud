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
     * 如果从课程获取：  查询课程中分配的课程消息
     * 如果从培训获取：  查询培训中分配的课程消息
     *
     * @param subscribeDTO
     * @return
     */
    RUserCourse getAssignCourseContent(CourseStudySocketSubscribeDTO subscribeDTO);
}
