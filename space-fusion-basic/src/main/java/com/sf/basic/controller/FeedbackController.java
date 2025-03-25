package com.sf.basic.controller;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.basic.model.dto.feedback.DevFeedbackDto;
import com.sf.basic.model.dto.feedback.HandleFeedbackDto;
import com.sf.basic.model.dto.feedback.QueryFeedbackDto;
import com.sf.basic.model.dto.feedback.SaveFeedbackDto;
import com.sf.basic.model.entity.BFeedback;
import com.sf.basic.model.entity.RFeedbackLog;
import com.sf.basic.model.enums.FeedbackStatusEnum;
import com.sf.basic.service.IBFeedbackService;
import com.sf.basic.service.IRFeedbackLogService;
import com.sf.basic.service.ISUserService;

import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * 问题反馈接口
 */
@Slf4j
@RestController
@RequestMapping("/feedback")
@SatPermission(apiDesc = "问题反馈接口")
public class FeedbackController {

    @Autowired
    private ISUserService userService;

    @Autowired
    private UserController userController;

    @Autowired
    private IBFeedbackService feedbackService;

    @Autowired
    private IRFeedbackLogService feedbackLogService;

    /**
     * 添加反馈接口。
     * <p>
     * 此方法用于接收用户提交的反馈信息，将其转换为实体并保存到数据库中，同时记录反馈日志。
     *
     * @param saveFeedbackDto 包含用户反馈信息的数据传输对象，需进行验证。
     * @return CommonResponse<?> 返回一个通用响应对象，表示操作成功。
     */
    @SatPermission(apiDesc = "添加反馈", satellite = false)
    @PostMapping(value = "/save")
    public CommonResponse<?> save(@RequestBody @Valid SaveFeedbackDto saveFeedbackDto) {
        BFeedback feedback = saveFeedbackDto.makeEntity(SpaceFusionStpUtil.getLoginId());
        feedback.setImages(saveFeedbackDto.getImages());
        feedbackService.save(feedback);
        feedbackLogService.save(feedback.makeLog());
        return CommonResponse.success();
    }


    /**
     * 获取反馈列表接口。
     * <p>
     * 此方法用于查询反馈信息，并将反馈按照状态进行分组。
     * 反馈列表根据更新时间降序排列，同时为每条反馈添加用户基本信息。
     *
     * @return CommonResponse<?> 返回一个通用响应对象，包含按状态分组的反馈列表。
     */
    @SatPermission(apiDesc = "反馈列表", satellite = false)
    @PostMapping(value = "/list")
    public CommonResponse<Map<FeedbackStatusEnum, List<BFeedback>>> list(@RequestBody QueryFeedbackDto queryFeedbackDto) {
        List<BFeedback> feedbackList = feedbackService.lambdaQuery().like(StrUtil.isNotBlank(queryFeedbackDto.getTitle())
                , BFeedback::getTitle, queryFeedbackDto.getTitle()).orderByDesc(BFeedback::getUpdateTime).list();
        Map<Long, UserBasicInfoVo> userScreenInfoVoMap = userService.basicInfoMap(new ArrayList<>());
        feedbackList.forEach(item -> {
            item.setUserBasicInfoVo(userScreenInfoVoMap.get(item.getUpdateAt()));
        });
        return CommonResponse.success(feedbackList.stream().collect(Collectors.groupingBy(BFeedback::getStatus)));
    }


    /**
     * 同意反馈接口。
     * <p>
     * 此方法用于处理用户同意某条反馈的请求。根据反馈的ID更新其状态为“已接受”，
     * 并记录用户提供的描述信息。
     *
     * @param handleFeedbackDto 包含反馈ID和描述信息的数据传输对象，需进行验证。
     * @return CommonResponse<?> 返回一个通用响应对象，表示操作成功。
     */
    @SatPermission(apiDesc = "同意反馈", satellite = false)
    @PostMapping(value = "/accept")
    public CommonResponse<?> accept(@RequestBody @Valid HandleFeedbackDto handleFeedbackDto) {
        changeStatus(handleFeedbackDto.getDataId(), FeedbackStatusEnum.ACCEPT, handleFeedbackDto.getDescription());
        return CommonResponse.success();
    }

    /**
     * 拒绝反馈接口。
     * <p>
     * 此方法用于处理用户拒绝某条反馈的请求。根据反馈的ID更新其状态为“已拒绝”。
     *
     * @param handleFeedbackDto 包含反馈ID和描述信息的数据传输对象，需进行验证。
     * @return CommonResponse<?> 返回一个通用响应对象，表示操作成功。
     */
    @SatPermission(apiDesc = "拒绝反馈", satellite = false)
    @PostMapping(value = "/reject")
    public CommonResponse<?> reject(@RequestBody @Valid HandleFeedbackDto handleFeedbackDto) {
        changeStatus(handleFeedbackDto.getDataId(), FeedbackStatusEnum.REJECT, handleFeedbackDto.getDescription());
        return CommonResponse.success();
    }

    /**
     * 反馈优化中接口。
     * <p>
     * 此方法用于将某条反馈的状态更新为“优化中”，表示该反馈正在进行处理。
     *
     * @param handleFeedbackDto 包含反馈ID和描述信息的数据传输对象，需进行验证。
     * @return CommonResponse<?> 返回一个通用响应对象，表示操作成功。
     */
    @SatPermission(apiDesc = "反馈优化中", satellite = false)
    @PostMapping(value = "/devIng")
    public CommonResponse<?> devIng(@RequestBody @Valid DevFeedbackDto handleFeedbackDto) {
        changeStatus(handleFeedbackDto.getDataId(), FeedbackStatusEnum.DEV_ING, handleFeedbackDto.getDescription(),
                JacksonUtil.toJsonString(handleFeedbackDto.getHandleUsers()));
        return CommonResponse.success();
    }

    /**
     * 反馈完成接口。
     * <p>
     * 此方法用于将某条反馈的状态更新为“已完成”，表示该反馈的处理工作已结束。
     *
     * @param handleFeedbackDto 包含反馈ID和描述信息的数据传输对象，需进行验证。
     * @return CommonResponse<?> 返回一个通用响应对象，表示操作成功。
     */
    @SatPermission(apiDesc = "反馈完成", satellite = false)
    @PostMapping(value = "/complete")
    public CommonResponse<?> complete(@RequestBody @Valid HandleFeedbackDto handleFeedbackDto) {
        changeStatus(handleFeedbackDto.getDataId(), FeedbackStatusEnum.COMPLETE, handleFeedbackDto.getDescription());
        return CommonResponse.success();
    }

    private void changeStatus(Long dataId, FeedbackStatusEnum statusEnum, String desc) {
        changeStatus(dataId, statusEnum, desc, StrUtil.EMPTY);
    }

    private void changeStatus(Long dataId, FeedbackStatusEnum statusEnum, String desc, String handleUsers) {
        BFeedback feedback = feedbackService.getById(dataId);
        if (ObjectUtil.isNull(feedback)) {
            throw new InvalidParamException("dataId");
        }
        feedback.setStatus(statusEnum);
        feedback.setHandleUsers(handleUsers);
        feedback.setUpdateAt(SpaceFusionStpUtil.getLoginId());
        feedback.setUpdateTime(LocalDateTime.now());
        feedbackService.updateById(feedback);

        RFeedbackLog feedbackLog = feedback.makeLog();
        feedbackLog.setDescription(desc);
        feedbackLogService.save(feedbackLog);
    }


    /**
     * 获取反馈处理日志接口。
     * <p>
     * 此方法用于查询与指定反馈ID相关的处理日志，并按照创建时间升序排列。
     * 同时为每条日志添加对应用户的基本信息。
     *
     * @param dataId 反馈的唯一标识符，用于指定要查询日志的反馈。
     * @return CommonResponse<List < RFeedbackLog>> 返回一个通用响应对象，包含反馈处理日志列表。
     */
    @SatPermission(apiDesc = "反馈处理日志", satellite = false)
    @PostMapping(value = "/getLogs")
    public CommonResponse<List<RFeedbackLog>> getLogs(@RequestParam Long dataId) {
        List<RFeedbackLog> feedbackLogList = feedbackLogService.lambdaQuery().eq(RFeedbackLog::getFeedbackId, dataId).orderByAsc(RFeedbackLog::getCreateTime).list();
        Map<Long, UserBasicInfoVo> userScreenInfoVoMap = userService.basicInfoMap(new ArrayList<>());
        feedbackLogList.forEach(item -> {
            item.setUserBasicInfoVo(userScreenInfoVoMap.get(item.getCreateAt()));
        });

        return CommonResponse.success(feedbackLogList);
    }


}