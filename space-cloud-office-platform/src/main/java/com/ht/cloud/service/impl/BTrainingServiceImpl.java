package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BTrainingMapper;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.dto.training.QueryTrainingDTO;
import com.ht.cloud.model.dto.training.SaveTrainingDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
@Slf4j
@Service
public class BTrainingServiceImpl extends ServiceImpl<BTrainingMapper, BTraining> implements IBTrainingService {

    @Autowired
    private BTrainingMapper trainingMapper;

    @Autowired
    private IRUserTrainingService userTrainingService;

    @Autowired
    private IRUserCourseContentService userCourseContentService;

    @Autowired
    private IRUserCourseService userCourseService;

    @Autowired
    private IRTrainingCourseService trainingCourseService;

    @Autowired
    private IRCourseContentService courseContentService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    public IRocketMQService rocketMQService;


    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    @Override
    public void saveAssignInfo(BTraining training, Long loginId) {
        List<RTrainingCourse> trainingCourses = trainingCourseService.lambdaQuery().eq(RTrainingCourse::getTrainingId, training.getId()).list();
        //先找到关联的课程
        Set<Long> courseSets = trainingCourses.stream().map(RTrainingCourse::getCourseId).collect(Collectors.toSet());

        //找到课程内容
        Map<Long, List<RCourseContent>> courseContentGroupMap = courseContentService.lambdaQuery().in(RCourseContent::getCourseId, courseSets).list().stream().collect(Collectors.groupingBy(RCourseContent::getCourseId));

        //进行用户提取
        List<KpiExamPlanRangeInfoDTO> assignInfo = JacksonUtil.jsonToList(training.getAssignInfo(), KpiExamPlanRangeInfoDTO.class);

        Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        Set<Long> userList = transRangeData(basicInfoVoMap, assignInfo);

        //转用户关联培训
        List<RUserTraining> userTrainings = transUserTrainingData(userList, training.getId(), loginId);

        //生成用户与课程的关联，并标识为培训
        List<RUserCourse> transUseCourseData = transUseCourseData(userList, courseSets, training.getId());
        Map<Long, List<RUserCourse>> userCourseMap = transUseCourseData.stream().collect(Collectors.groupingBy(RUserCourse::getUserId));

        //用户课程记录
        userCourseService.saveBatch(transUseCourseData);
        //用户培训记录
        userTrainingService.saveBatch(userTrainings);

        //培训关联的课程
        userCourseContentService.saveBatch(transUserCourseContentData(userList, userCourseMap, courseContentGroupMap, training.getId()));
        //统一发送卡片通知
        String content = String.format("您有新的培训任务《%s》，培训时间 %s~%s，请安排时间参加~", training.getTitle()
                , LocalDateTimeUtil.formatNormal(training.getTrainStartTime()) ,LocalDateTimeUtil.formatNormal(training.getTrainEndTime()));
        sendDingCard(content,training,userList.stream().toList());
    }

    @Override
    public void cancelTraining(BTraining training, List<Long> userList) {
        String content = String.format("您的培训任务《%s》已取消！！！！", training.getTitle());
        sendDingCard(content,training,userList);
    }

    @Override
    public void completeTraining(BTraining training, Long userId) {
        String content = String.format("您的培训任务《%s》已完成！！！！", training.getTitle());
        sendDingCard(content,training,List.of(userId));
    }


    @Override
    public void sendDingCard(String content, BTraining training, List<Long> userList){
        // 构造钉钉消息内容
        rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, DingCardNotifyBO.makeNotify(SystemCodeEnum.OFFICE_PLATFORM, content,userList,training.getId(), DingCardRedirectEnum.TRAINING));
    }


    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    @Override
    public void saveData(SaveTrainingDTO trainingDTO, List<Long> removeIds) {
        BTraining training = trainingDTO.transEty(trainingDTO.getUpdatedBy());
        saveOrUpdate(training);
        List<RTrainingCourse> saveList = trainingDTO.transEnyList();
        if (CollectionUtil.isNotEmpty(saveList)) {
            trainingCourseService.saveBatch(saveList);
        }
        if (CollectionUtil.isNotEmpty(removeIds)) {
            trainingCourseService.lambdaUpdate().eq(RTrainingCourse::getTrainingId, training.getId()).in(RTrainingCourse::getCourseId, removeIds).remove();
        }
    }

    @Override
    public Page<BTraining> listPage(QueryTrainingDTO queryDto) {
        return trainingMapper.listPage(queryDto);
    }

    private List<RUserTraining> transUserTrainingData(Set<Long> userList, Long trainingId, Long loginId) {
        return userList.stream().map(userId -> new RUserTraining(userId, trainingId, loginId)).toList();
    }

    private List<RUserCourse> transUseCourseData(Set<Long> userList, Set<Long> courseSets, Long trainingId) {
        List<RUserCourse> dataList = new ArrayList<>();
        userList.forEach(userId -> {
            courseSets.forEach((courseId) -> dataList.add(new RUserCourse(userId, courseId, trainingId)));
        });
        return dataList;
    }

    private List<RUserCourseContent> transUserCourseContentData(Set<Long> userList,
                                                                Map<Long, List<RUserCourse>> userCourseMap,
                                                                Map<Long, List<RCourseContent>> courseContentGroupMap, Long trainingId) {
        List<RUserCourseContent> dataList = new ArrayList<>();
        userList.forEach(userId -> {
            //用户课程
            userCourseMap.getOrDefault(userId,new ArrayList<>()).forEach((userCourse) -> {
                //用户课件
                courseContentGroupMap.getOrDefault(userCourse.getCourseId(),new ArrayList<>()).forEach((courseContent) -> {
                    dataList.add(new RUserCourseContent(userId, courseContent.getId(), userCourse.getId(), courseContent.getCourseId(), trainingId));
                });
            });
        });
        return dataList;
    }

    private Set<Long> transRangeData(Map<Long, UserBasicInfoVo> basicInfoVoMap, List<KpiExamPlanRangeInfoDTO> assignInfo) {
        Set<Long> userList = new HashSet<>();
        if (CollectionUtil.isEmpty(assignInfo)) {
            userList.addAll(
                    basicInfoVoMap.keySet()
            );
        } else {
            assignInfo.forEach(assignInfoItem->{
               if( assignInfoItem.isUser()){
                   userList.addAll(assignInfoItem.getDataIds());
               }else{
                   spaceFusionBasicFeignService.getDeptIdEmployeesInfo(assignInfoItem.getDataIds()).getInfo().forEach((deptId,users)->{
                       Set<Long> addUsers =  users.stream().map(UserBasicInfoVo::getId).collect(Collectors.toSet());
                       if(CollectionUtil.isNotEmpty(addUsers)){
                           userList.addAll(addUsers);
                       }
                   });
               }
            });
        }
        return userList;
    }
}
