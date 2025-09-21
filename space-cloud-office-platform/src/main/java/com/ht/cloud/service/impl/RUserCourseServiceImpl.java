package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.dao.mapper.RUserCourseMapper;
import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.entity.RUserCourseContent;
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
    public RUserCourse getAssignCourse(CourseStudySocketSubscribeDTO subscribeDTO, Long courseId) {
        Long trainingId = subscribeDTO.getTrainingId();
        RUserCourse userCourse = lambdaQuery()
                .eq(RUserCourse::getCourseId,courseId)
                .eq(RUserCourse::getUserId,subscribeDTO.getLoginId())
                .eq(ObjectUtil.isNotNull(trainingId), RUserCourse::getTrainingId, trainingId)
                .isNull(ObjectUtil.isNull(trainingId), RUserCourse::getTrainingId)
                .one();
        if(ObjectUtil.isNull(userCourse)){
            userCourse = new RUserCourse(subscribeDTO.getLoginId(),courseId,subscribeDTO.getTrainingId());
            save(userCourse);
        }
        return userCourse;
    }
}
