package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.RCourseContent;
import com.ht.cloud.model.entity.RUserCourse;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.ht.cloud.dao.mapper.RUserCourseContentMapper;
import com.ht.cloud.model.entity.RUserTraining;
import com.ht.cloud.model.socket.CourseStudySocketSubscribeDTO;
import com.ht.cloud.service.IRCourseContentService;
import com.ht.cloud.service.IRUserCourseContentService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IRUserCourseService;
import com.ht.cloud.service.IRUserTrainingService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.SpringUtil;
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
@Service
public class RUserCourseContentServiceImpl extends ServiceImpl<RUserCourseContentMapper, RUserCourseContent> implements IRUserCourseContentService {

    @Autowired
    private IRUserTrainingService userTrainingService;

    @Autowired
    private IRUserCourseService userCourseService;

    @Autowired
    private IRCourseContentService courseContentService;


    @Override
    public RUserCourseContent getAssignCourseContent(CourseStudySocketSubscribeDTO subscribeDTO) {
        RCourseContent courseContent =   courseContentService.getById(subscribeDTO.getDataId());
        if(ObjectUtil.isNotNull(courseContent)){
            throw  new InvalidParamException("dataID错误");
        }
        //判读课程是否由权限，如果由权限，开启访问
        RUserCourseContent userCourseContent = lambdaQuery()
                .eq(RUserCourseContent::getCourseContentId,subscribeDTO.getDataId())
                .eq(RUserCourseContent::getUserId,subscribeDTO.getLoginId())
                .one();

        if(!subscribeDTO.isTraining()){
            if(ObjectUtil.isNotNull(userCourseContent)) {
                userCourseContent  = new RUserCourseContent(subscribeDTO.getLoginId(), subscribeDTO.getDataId(),courseContent.getCourseId());

            }
            RUserCourse userCourse = SpringUtil.getBean(IRUserCourseService.class).getAssignCourse(subscribeDTO.getLoginId(),userCourseContent.getRefId());
            userCourseContent.setUserRefId(userCourse.getId());
            SpringUtil.getBean(IRUserCourseContentService.class).saveOrUpdate(userCourseContent);
        }
        return userCourseContent;
    }

    @Override
    public void handleRootStatus(RUserCourseContent userCourse) {

       Map<UserCourseStatusEnum, List<RUserCourseContent>> statusEnumListMap = lambdaQuery()
                .eq(RUserCourseContent::getRefId,userCourse.getRefId())
                .eq(userCourse.getFromTraining() ,RUserCourseContent::getFromTraining,userCourse.getFromTraining() )
                .eq(RUserCourseContent::getUserId,userCourse.getUserId())
                .list().stream().collect(Collectors.groupingBy(RUserCourseContent::getStatus));

       if(statusEnumListMap.keySet().size() == 1 ){
           if(userCourse.getFromTraining()){
               userTrainingService.lambdaUpdate()
                       .eq(RUserTraining::getId,userCourse.getUserRefId())
                       .set(RUserTraining::getStatus,UserCourseStatusEnum.ING)
                       .set(RUserTraining::getUpdatedAt, LocalDateTime.now()).update();
           }else {
               userCourseService.lambdaUpdate()
                       .eq(RUserCourse::getId,userCourse.getUserRefId())
                       .set(RUserCourse::getStatus,UserCourseStatusEnum.ING)
                       .set(RUserCourse::getUpdatedAt, LocalDateTime.now()).update();
           }

       }
    }

}
