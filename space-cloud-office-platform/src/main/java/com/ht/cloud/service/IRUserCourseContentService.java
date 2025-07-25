package com.ht.cloud.service;

import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.socket.CourseStudySocketSubscribeDTO;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-07-07
 */
public interface IRUserCourseContentService extends IService<RUserCourseContent> {

    RUserCourseContent getAssignCourseContent(CourseStudySocketSubscribeDTO subscribeDTO);

    void handleRootStatus(RUserCourseContent userCourse);
}
