package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.dao.mapper.RUserCourseMapper;
import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.socket.CourseStudySocketSubscribeDTO;
import com.ht.cloud.service.IRUserCourseService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-07-02
 */
@Service
public class RUserCourseServiceImpl extends ServiceImpl<RUserCourseMapper, RUserCourse> implements IRUserCourseService {

    @Override
    public RUserCourse getAssignCourse(Long userId, Long courseId) {
        RUserCourse userCourse = lambdaQuery()
                .eq(RUserCourse::getCourseId,courseId)
                .eq(RUserCourse::getUserId,userId)
                .one();
        if(ObjectUtil.isNull(userCourse)){
            userCourse = new RUserCourse(userId,courseId);
            saveOrUpdate(userCourse);
        }
        return userCourse;
    }
}
