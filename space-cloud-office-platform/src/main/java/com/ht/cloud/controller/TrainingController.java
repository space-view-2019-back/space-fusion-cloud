package com.ht.cloud.controller;

import cn.dev33.satoken.httpauth.basic.SaHttpBasicUtil;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.lang.hash.Hash;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.enums.TrainingStatusEnum;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.dto.training.PushTrainingDTO;
import com.ht.cloud.model.dto.training.QueryTrainingDTO;
import com.ht.cloud.model.dto.training.SaveTrainingDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.training.PlayTrainingVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.DingCardTypeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.*;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 培训API
 */

@Slf4j
@RestController
@RequestMapping("/training")
@SatPermission(apiDesc = "培训API", satellite = false)
public class TrainingController {

    @Autowired
    private IRCourseContentService courseContentService;

    @Autowired
    private IBCourseService courseService;

    @Autowired
    private IBLevelDictService levelDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBTrainingService trainingService;

    @Autowired
    private IRUserTrainingService userTrainingService;

    @Autowired
    private IRTrainingCourseService trainingCourseService;

    @Autowired
    private IRUserCourseContentService userCourseContentService;


    @Autowired
    private IRUserCourseService userCourseService;

    /**
     * 保存培训计划
     *
     * @param trainingDTO
     * @return
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存培训计划", satellite = false)
    public CommonResponse<String> save(@RequestBody @Valid SaveTrainingDTO trainingDTO) {
        trainingDTO.setUpdatedBy(SpaceFusionStpUtil.getLoginId());
        if (!trainingDTO.isAssignAll()) {
            EntityValidateUtil.valid(trainingDTO.getAssignInfo());
            //再校验ID是否正确
        } else {
            trainingDTO.setAssignInfo(new ArrayList<>());
        }
        if (!levelDictService.allDictId(LevelDictTypeEnum.TRAINING_TYPE).contains(trainingDTO.getCategoryId())) {
            return CommonResponse.error("categoryId");
        }
        List<Long> cacheIds = new ArrayList<>();
        if (ObjectUtil.isNotNull(trainingDTO.getId())) {
            BTraining training =  trainingService.getById(trainingDTO.getId());
            if (ObjectUtil.isNull(training) && training.isPlay()) {
                return CommonResponse.error("禁止编辑！！");
            }
            cacheIds.addAll(trainingCourseService.lambdaQuery().eq(RTrainingCourse::getTrainingId, trainingDTO.getId()).list().stream().map(RTrainingCourse::getCourseId).toList());
        }
        Long validCount = courseService.lambdaQuery().in(BCourse::getId, trainingDTO.getCourseList()).count();
        if (validCount.intValue() != trainingDTO.getCourseList().size()) {
            return CommonResponse.error("courseList");
        }
        cacheIds.removeIf(item -> trainingDTO.getCourseList().contains(item));
        trainingService.saveData(trainingDTO, cacheIds);
        return CommonResponse.success();
    }

    /**
     * 培训任务
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页查询录音信息列表
     */
    @SatPermission(apiDesc = "培训任务-分页", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<BTraining>> listPage(@RequestBody @Valid QueryTrainingDTO queryDto) {
        if (!queryDto.isUser()) {
            if (SpaceFusionStpUtil.isCommonUser()) {
                queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
            } else {
                queryDto.setUserId(null);
            }
        } else {
            queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
        }
        Page<BTraining> dataPage = trainingService.listPage(queryDto);
        if (CollectionUtil.isNotEmpty(dataPage.getRecords())) {
            Map<Long, List<RTrainingCourse>> courseIdGroup = trainingCourseService.lambdaQuery().in(RTrainingCourse::getTrainingId, dataPage.getRecords().stream().map(BTraining::getId).toList())
                    .list().stream().collect(Collectors.groupingBy(RTrainingCourse::getTrainingId));
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            dataPage.getRecords().forEach(data -> {
                data.initAssign();
                data.setCreatInfo(userBasicInfoVoMap.get(data.getCreatedBy()));
                data.setCourseList(courseIdGroup.getOrDefault(data.getId(), new ArrayList<>()).stream().map(RTrainingCourse::getCourseId).toList());
            });

            if (queryDto.isUser()) {
                Map<Long, UserCourseStatusEnum> userStatusMap = userTrainingService.lambdaQuery()
                        .eq(RUserTraining::getUserId, queryDto.getUserId())
                        .in(RUserTraining::getTrainingId, dataPage.getRecords().stream().map(BTraining::getId).toList())
                        .list().stream().collect(Collectors.toMap(RUserTraining::getTrainingId, RUserTraining::getStatus));

                dataPage.getRecords().forEach(data -> {
                    data.setStudyStatus(userStatusMap.getOrDefault(data.getCreatedBy(), UserCourseStatusEnum.ING));
                });
            }
        }
        return CommonResponse.success(dataPage);
    }


    private void validTraining(BTraining training) {
        if (TrainingStatusEnum.END.equals(training.getStatus())) {
            throw new InvalidParamException("当前培训已经结束！！！无法执行相关操作");
        }
    }

    /**
     * 培训发布
     */
    @SatPermission(apiDesc = "培训发布", satellite = false)
    @PostMapping("/push")
    public CommonResponse<String> push(@RequestBody @Valid PushTrainingDTO trainingDTO) {
        BTraining training = trainingService.getById(trainingDTO.getId());
        if (ObjectUtil.isNull(training)) {
            return CommonResponse.errorID();
        }
        validTraining(training);
        if (!trainingDTO.getStatus().isOperate()) {
            return CommonResponse.error("当前状态不允许操作");
        }
        trainingService.lambdaUpdate().eq(BTraining::getId, trainingDTO.getId())
                .set(BTraining::getStatus, trainingDTO.getStatus()).update();
        //这里限定状态
        if (TrainingStatusEnum.CANCEL.equals(trainingDTO.getStatus())) {
            List<Long> trainingUserList = userTrainingService.lambdaQuery().eq(RUserTraining::getTrainingId, trainingDTO.getId()).list().stream().map(RUserTraining::getUserId).toList();
            trainingService.cancelTraining(training, trainingUserList);

            //取消发布 数据清空
            userTrainingService.lambdaUpdate().eq(RUserTraining::getTrainingId, trainingDTO.getId()).remove();
            userCourseService.lambdaUpdate().eq(RUserCourse::getTrainingId, trainingDTO.getId()).remove();
            userCourseContentService.lambdaUpdate().eq(RUserCourseContent::getTrainingId, trainingDTO.getId()).remove();
        } else {
            //发布生成数据
            trainingService.saveAssignInfo(training, SpaceFusionStpUtil.getLoginId());
        }
        return CommonResponse.success();
    }

    /**
     * 显示播放详情
     *
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "显示播放详情", satellite = false)
    @GetMapping("/showPlayDetail")
    public CommonResponse<PlayTrainingVO> showPlayDetail(@RequestHeader("referer") String referer, @RequestParam Long dataId) {
        BTraining training = trainingService.getById(dataId);
        if (ObjectUtil.isNull(training)) {
            return CommonResponse.errorID();
        }
        if(!training.isPlay()){
            return CommonResponse.error("当前培训已下线，无法光看");
        }
        PlayTrainingVO playCourseVO = new PlayTrainingVO(training);
        List<Long> courseIds = trainingCourseService.lambdaQuery().eq(RTrainingCourse::getTrainingId, dataId).list().stream().map(RTrainingCourse::getCourseId).toList();
        playCourseVO.setCourseVOS(courseService.showPlayDetail(courseIds, dataId));
        return CommonResponse.success(playCourseVO);
    }


    /**
     * 删除培训计划
     *
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "删除培训计划", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        trainingService.lambdaUpdate().eq(BTraining::getId, id).set(BTraining::getDelFlag, DeleteFlagEnum.REMOVE).update();
        return CommonResponse.success();
    }

    /**
     * 用户培训进度
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "用户培训进度", satellite = false)
    @PostMapping("/userProgress")
    public CommonResponse<List<RUserTraining>> userProgress(@RequestParam("id") Long id) {
        List<RUserTraining> trainingServices =  userTrainingService.lambdaQuery().eq(RUserTraining::getTrainingId, id)
                .orderByDesc(RUserTraining::getStatus)
                .orderByDesc(RUserTraining::getUpdatedAt).list();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        trainingServices.forEach(data -> {
            data.setUserInfo(userBasicInfoVoMap.get(data.getCreatedBy()));
        });
        return CommonResponse.success();
    }

}