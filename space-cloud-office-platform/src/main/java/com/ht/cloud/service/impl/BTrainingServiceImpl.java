package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BTrainingMapper;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.dto.training.QueryTrainingDTO;
import com.ht.cloud.model.dto.training.SaveTrainingDTO;
import com.ht.cloud.model.entity.BTraining;
import com.ht.cloud.model.entity.RTrainingCourse;
import com.ht.cloud.model.entity.RUserCourseContent;
import com.ht.cloud.model.entity.RUserTraining;
import com.ht.cloud.service.IBTrainingService;
import com.ht.cloud.service.IRTrainingCourseService;
import com.ht.cloud.service.IRUserCourseContentService;
import com.ht.cloud.service.IRUserTrainingService;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
@Service
public class BTrainingServiceImpl extends ServiceImpl<BTrainingMapper, BTraining> implements IBTrainingService {

    @Autowired
    private IRUserTrainingService userTrainingService;

    @Autowired
    private IRUserCourseContentService userCourseContentService;

    @Autowired
    private IRTrainingCourseService trainingCourseContentService;

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    @Override
    public void saveAssignInfo(BTraining training, Long loginId) {
        List<RTrainingCourse> trainingCourseContents = trainingCourseContentService.lambdaQuery().eq(RTrainingCourse::getTrainingId, training.getId()).list();
        //先找到关联的课程
        Map<Long, RTrainingCourse> courseContentMap = trainingCourseContents.stream().collect(Collectors.toMap(RTrainingCourse::getId, Function.identity()));
        List<KpiExamPlanRangeInfoDTO> assignInfo = JacksonUtil.jsonToList(training.getAssignInfo(), KpiExamPlanRangeInfoDTO.class);
        Set<Long> userList = transRangeData(assignInfo);
        List<RUserTraining> userTrainings = transUserTrainingData(userList, training.getId(), loginId);
        Map<Long, RUserTraining> userTrainingMap =   userTrainings.stream().collect(Collectors.toMap(RUserTraining::getUserId,Function.identity()));
        userTrainingService.saveBatch(transUserTrainingData(userList, training.getId(), loginId));
        userCourseContentService.saveBatch(transUserCourseContentData(userList, courseContentMap, userTrainingMap,training.getId()));
    }

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    @Override
    public void saveData(SaveTrainingDTO trainingDTO, List<Long> removeIds) {
        BTraining course = trainingDTO.transEty(trainingDTO.getUpdatedBy());
        save(course);
        List<RTrainingCourse> saveList = trainingDTO.transEnyList();
        if (CollectionUtil.isNotEmpty(saveList)) {
            trainingCourseContentService.saveBatch(saveList);
        }
        if (CollectionUtil.isNotEmpty(removeIds)) {
            trainingCourseContentService.lambdaUpdate().in(RTrainingCourse::getId, removeIds).remove();
        }
    }

    @Override
    public Page<BTraining> listPage(QueryTrainingDTO queryDto) {
        return null;
    }

    private List<RUserTraining> transUserTrainingData(Set<Long> userList, Long trainingId, Long loginId) {
        return userList.stream().map(userId -> new RUserTraining(userId, trainingId, loginId)).toList();
    }

    private List<RUserCourseContent> transUserCourseContentData(Set<Long> userList, Map<Long, RTrainingCourse> courseContentMap, Map<Long, RUserTraining> userTrainingMap , Long trainingId) {
        List<RUserCourseContent> dataList = new ArrayList<>();
        userList.forEach(userId -> {
            courseContentMap.forEach((dataId, courseContent) -> {
                dataList.add(new RUserCourseContent(userId, courseContent.getCourseId(),userTrainingMap.get(userId).getId(), trainingId));
            });
        });
        return dataList;
    }

    private Set<Long> transRangeData(List<KpiExamPlanRangeInfoDTO> assignInfo) {
        Set<Long> userList = new HashSet<>();
        assignInfo.forEach(item -> {
            if (item.isUser()) {
                userList.addAll(item.getDataIds());
            }

        });
        return userList;
    }
}
