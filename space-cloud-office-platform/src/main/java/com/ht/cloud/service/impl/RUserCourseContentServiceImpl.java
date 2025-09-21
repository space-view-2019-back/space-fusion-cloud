package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.TrainingStatusEnum;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.dao.mapper.RUserCourseContentMapper;
import com.ht.cloud.model.socket.CourseStudySocketSubscribeDTO;
import com.ht.cloud.service.*;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-07-07
 */
@Slf4j
@Service
public class RUserCourseContentServiceImpl extends ServiceImpl<RUserCourseContentMapper, RUserCourseContent> implements IRUserCourseContentService {

    @Autowired
    private IRUserTrainingService userTrainingService;

    @Autowired
    private IRUserCourseService userCourseService;

    @Autowired
    private IRCourseContentService courseContentService;

    @Autowired
    private IBTrainingService trainingService;

    @Override
    public RUserCourseContent getAssignCourseContent(CourseStudySocketSubscribeDTO subscribeDTO) {

        RCourseContent courseContent =   courseContentService.getById(subscribeDTO.getDataId());
        if(ObjectUtil.isNull(courseContent)){
            throw  new InvalidParamException("dataID错误");
        }

        Long trainingId = subscribeDTO.getTrainingId();
        //判读课程是否由权限，如果由权限，开启访问
        RUserCourseContent userCourseContent = lambdaQuery()
                .eq(RUserCourseContent::getCourseContentId,subscribeDTO.getDataId())
                .eq(RUserCourseContent::getUserId,subscribeDTO.getLoginId())
                .eq(ObjectUtil.isNotNull(trainingId), RUserCourseContent::getTrainingId, trainingId)
                .isNull(ObjectUtil.isNull(trainingId), RUserCourseContent::getTrainingId)
                .one();

        //如果是培训，要动态创建信息
        if(ObjectUtil.isNull(trainingId)){
            if(ObjectUtil.isNull(userCourseContent)) {
                userCourseContent  = new RUserCourseContent(subscribeDTO.getLoginId(), subscribeDTO.getDataId(),courseContent.getCourseId());
            }
            RUserCourse userCourse = SpringUtil.getBean(IRUserCourseService.class).getAssignCourse(subscribeDTO,userCourseContent.getCourseId());
            userCourseContent.setUserCourseId(userCourse.getId());
            SpringUtil.getBean(IRUserCourseContentService.class).saveOrUpdate(userCourseContent);
        }else {
            BTraining training = trainingService.getById(trainingId);
            if(ObjectUtil.isNull(training) || !training.isPlay() ) {
                throw new InvalidParamException( "培训暂未开开放，请稍后尝试 "+trainingId);
            }
        }
        userCourseContent.setCourseContent(courseContent);
        return userCourseContent;
    }

    @Override
    public void handleRootStatus(RUserCourseContent userCourse) {
       Map<UserCourseStatusEnum, List<RUserCourseContent>> statusEnumListMap = lambdaQuery()
                .eq(RUserCourseContent::getUserId,userCourse.getUserId())
               .eq(RUserCourseContent::getUserCourseId,userCourse.getUserCourseId())
                .eq(ObjectUtil.isNotNull(userCourse.getTrainingId() ), RUserCourseContent::getTrainingId,userCourse.getTrainingId() )
                .list().stream().collect(Collectors.groupingBy(RUserCourseContent::getStatus));

       if(statusEnumListMap.keySet().size() == 1 ){
           userCourseService.lambdaUpdate()
                   .eq(RUserCourse::getId,userCourse.getUserCourseId())
                   .set(RUserCourse::getStatus,UserCourseStatusEnum.END)
                   .set(RUserCourse::getUpdatedAt, LocalDateTime.now()).update();
           log.info("课程已完成 {} ",userCourse.getUserCourseId());
           if(ObjectUtil.isNotNull(userCourse.getTrainingId())){
               Map<UserCourseStatusEnum, List<RUserCourse>> subStatusEnumListMap = userCourseService.lambdaQuery()
                       .eq(RUserCourse::getTrainingId,userCourse.getTrainingId())
                       .eq(RUserCourse::getUserId,userCourse.getUserId())
                       .list().stream().collect(Collectors.groupingBy(RUserCourse::getStatus));
               if(subStatusEnumListMap.keySet().size() == 1 ){
                   userTrainingService.lambdaUpdate()
                           .eq(RUserTraining::getTrainingId,userCourse.getTrainingId())
                           .eq(RUserTraining::getUserId,userCourse.getUserId())
                           .set(RUserTraining::getStatus,UserCourseStatusEnum.END)
                           .set(RUserTraining::getUpdatedAt, LocalDateTime.now()).update();
                   log.info("培训已完成 {} ",userCourse.getCourseId());
                   trainingService.completeTraining(trainingService.getById(userCourse.getTrainingId()),userCourse.getUserId());
               }
           }
       }
    }

}
