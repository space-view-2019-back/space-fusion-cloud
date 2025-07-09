package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.enums.TrainingStatusEnum;
import com.ht.cloud.model.dto.course.QueryCourseDTO;
import com.ht.cloud.model.dto.training.PushTrainingDTO;
import com.ht.cloud.model.dto.training.QueryTrainingDTO;
import com.ht.cloud.model.dto.training.SaveTrainingDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.*;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
    private IBLevelDictService levelDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBTrainingService trainingService;

    @Autowired
    private IRUserTrainingService userTrainingService;

    @Autowired
    private IRTrainingCourseContentService trainingCourseContentService;

    @Autowired
    private IRUserCourseContentService userCourseContentService;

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
        if(!trainingDTO.isAssignAll()){
            EntityValidateUtil.valid(trainingDTO.getAssignInfo());
            //再校验ID是否正确
        }else{
            trainingDTO.setAssignInfo(new ArrayList<>());
        }

        if (!levelDictService.allDictId(LevelDictTypeEnum.TRAINING_TYPE).contains(trainingDTO.getCategoryId())) {
            return CommonResponse.error("categoryId");
        }
        List<Long> cacheIds = new ArrayList<>();
        if (ObjectUtil.isNotNull(trainingDTO.getId())) {
            if (ObjectUtil.isNull(trainingService.getById(trainingDTO.getId()))) {
                return CommonResponse.errorID();
            }
            cacheIds.addAll(trainingCourseContentService.lambdaQuery().select(RTrainingCourseContent::getId).eq(RTrainingCourseContent::getTrainingId, trainingDTO.getId()).list().stream().map(RTrainingCourseContent::getCourseContentId).toList());
        }
        Long validCount = courseContentService.lambdaQuery().in(RCourseContent::getId, trainingDTO.getCourseContentList()).count();
        if (validCount.intValue() != trainingDTO.getCourseContentList().size()) {
            return CommonResponse.error("courseContentList");
        }
        List<Long> updateIds = trainingDTO.getCourseContentList();
        if (CollectionUtil.isNotEmpty(updateIds)) {
            updateIds.forEach(item -> {
                if (!cacheIds.contains(item)) {
                    throw new InvalidParamException("异常课程内容ID：" + item);
                }
            });
        }
        cacheIds.removeIf(item -> !updateIds.contains(item));
        trainingService.saveData(trainingDTO, cacheIds);
        return CommonResponse.success();
    }

    /**
     * 分页培训任务
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页查询录音信息列表
     */
    @SatPermission(apiDesc = "课程查询-分页", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<BTraining>> listPage(@RequestBody @Valid QueryTrainingDTO queryDto) {
        if (!queryDto.isUser()) {
            if (SpaceFusionStpUtil.isCommonUser()) {
                queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
            } else {
                queryDto.setUserId(null);
            }
        }
        Page<BTraining> dataPage = trainingService.listPage(queryDto);
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        dataPage.getRecords().forEach(data -> {
            data.setCreatInfo(userBasicInfoVoMap.get(data.getCreatedBy()));

        });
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
        //这里限定状态
        if (TrainingStatusEnum.CANCEL.equals(training.getStatus())) {
            //取消发布 数据清空
            userTrainingService.lambdaUpdate().eq(RUserTraining::getTrainingId, trainingDTO.getId()).remove();
            userCourseContentService.lambdaUpdate().eq(RUserCourseContent::getTrainingId, trainingDTO.getId()).remove();
        } else {
            //发布生成数据
            trainingService.saveAssignInfo(training, SpaceFusionStpUtil.getLoginId());
        }
        return CommonResponse.success();
    }

}