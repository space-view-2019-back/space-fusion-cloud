package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.enums.TransCodingStatusEnum;
import com.ht.cloud.model.dto.course.QueryCourseDTO;
import com.ht.cloud.model.dto.course.SaveCourseDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.dao.mapper.BCourseMapper;
import com.ht.cloud.model.vo.course.PlayCourseContentVO;
import com.ht.cloud.model.vo.course.PlayCourseVO;
import com.ht.cloud.service.*;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.dto.file.FileTransDTO;
import com.sf.core.model.enums.DataAuthEnum;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
@Slf4j
@Service
public class BCourseServiceImpl extends ServiceImpl<BCourseMapper, BCourse> implements IBCourseService {

    @Autowired
    private BCourseMapper courseMapper;

    @Autowired
    private IRCourseContentService courseContentService;

    @Autowired
    private IRDataAuthService dataAuthService;

    @Autowired
    private IRUserCourseContentService userCourseContentService;

    @Autowired
    private IRUserCourseService userCourseService;
    @Autowired
    private IRedisService redisService;

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    @Override
    public void saveData(SaveCourseDTO saveCourseDTO, List<Long> removeIds, String storagePath) {
        BCourse course = saveCourseDTO.transEty(saveCourseDTO.getUpdatedBy());
        saveOrUpdate(course);
        List<RCourseContent> saveList = saveCourseDTO.transEnyList();
        if (CollectionUtil.isNotEmpty(saveList)) {
            courseContentService.saveOrUpdateBatch(saveList);
            saveList.stream().filter(item -> item.getFileCache().isUpload()).forEach(item -> {
                File srcFile = new File(storagePath, item.getStorageName());
                String redisId = String.valueOf(item.getId());
                switch (item.getContentType()) {
                    case PPT -> {
                        redisService.hSet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_LIBRE_OFFICE_TRANS,redisId, FileTransDTO.makePdfPng(srcFile.getPath()).toJson());
                    }
                    case VIDEO -> {
                        redisService.hSet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_LIBRE_OFFICE_TRANS,redisId, FileTransDTO.makeMp4H264(srcFile.getPath()).toJson());
                    }
                }
                redisService.convertAndSend(SfCoreRedisGlobalConstant.TOPIC_LIBRE_OFFICE_TRANS_HANDLE,redisId);
            });
        }
        if (CollectionUtil.isNotEmpty(removeIds)) {
            courseContentService.lambdaUpdate().in(RCourseContent::getId, removeIds).remove();
        }
        dataAuthService.lambdaUpdate().eq(RDataAuth::getRefId, course.getId()).eq(RDataAuth::getDataType, DataAuthEnum.COURSE).remove();
        if (CollectionUtil.isNotEmpty(saveCourseDTO.getAssignInfo())) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                //直接做授权，如果移除吊了用户，这个用户就看不到了
                List<RDataAuth> dataAuthList = new ArrayList<>();
                if (!saveCourseDTO.isAssignAll()) {
                    saveCourseDTO.getAssignInfo().forEach(item -> dataAuthList.addAll(item.transEty(DataAuthEnum.COURSE, course.getId())));
                } else {
                    dataAuthList.add(new RDataAuth(DataAuthEnum.COURSE, course.getId(), null, false));
                }
                dataAuthService.saveBatch(dataAuthList);
            });
        }
    }

    @Override
    public Page<BCourse> listPage(QueryCourseDTO queryDto) {
        return courseMapper.listPage(queryDto);
    }

    @Override
    public List<PlayCourseVO> showPlayDetail(List<Long> dataIds,Long trainingId) {
        List<BCourse> courses = lambdaQuery().in(BCourse::getId, dataIds).list();
        if (courses.size() != dataIds.size()) {
            throw new InvalidParamException("ID异常");
        }

        Long loginId = SpaceFusionStpUtil.getLoginId();

        Map<Long, RUserCourse> userCourseMap = userCourseService.lambdaQuery()
                .in(RUserCourse::getCourseId, dataIds)
                .eq(RUserCourse::getUserId, loginId)
                .eq(ObjectUtil.isNotNull(trainingId), RUserCourse::getTrainingId, trainingId)
                .isNull(ObjectUtil.isNull(trainingId), RUserCourse::getTrainingId)
                .list().stream().collect(Collectors.toMap(RUserCourse::getCourseId, Function.identity()));
        String hostPath = SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.REMOTE_COURSE_FILE_CFG, RemoteFileCfg.class).getHostPath();

        Map<Long, List<RCourseContent>> rCourseContentGroups = courseContentService.lambdaQuery().in(RCourseContent::getCourseId, dataIds).list().stream().collect(Collectors.groupingBy(RCourseContent::getCourseId));

        Map<Long, List<RUserCourseContent>> userCourseContentGroupMap = userCourseContentService.lambdaQuery()
                .eq(RUserCourseContent::getUserId, loginId)
                .eq(ObjectUtil.isNotNull(trainingId), RUserCourseContent::getTrainingId, trainingId)
                .isNull(ObjectUtil.isNull(trainingId), RUserCourseContent::getTrainingId)
                .in(RUserCourseContent::getCourseId, dataIds).list().stream().collect(Collectors.groupingBy(RUserCourseContent::getCourseId));

        return courses.stream().map(course -> {
            PlayCourseVO playCourseVO = new PlayCourseVO(course);
            if (userCourseMap.containsKey(course.getId())) {
                playCourseVO.setCourseStatus(userCourseMap.get(course.getId()).getStatus());
            }
            Map<Long, RUserCourseContent> userCourseContentMap = userCourseContentGroupMap.getOrDefault(course.getId(),new ArrayList<>()).stream().collect(Collectors.toMap(RUserCourseContent::getCourseContentId, Function.identity()));
            playCourseVO.setCourseContents(
                    rCourseContentGroups.getOrDefault(course.getId(),new ArrayList<>()).stream().map(item -> new PlayCourseContentVO(item, hostPath, userCourseContentMap.get(item.getId()))).toList()
            );
            return playCourseVO;

        }).toList();

    }
}
