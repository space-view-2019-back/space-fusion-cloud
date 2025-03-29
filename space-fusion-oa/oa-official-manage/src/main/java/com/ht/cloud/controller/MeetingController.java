package com.ht.cloud.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingTypeShowEnum;
import com.ht.cloud.model.dto.meeting.QueryAppointDateMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.vo.meeting.MeetingDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRMeetingRoomDeviceService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 会议管理控制器
 * 处理会议增删改查
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "会议管理", satellite = false)
@RequestMapping("/meeting")
public class MeetingController {

    /**
     * 流程服务
     */
    @Autowired
    private IBProcessService processService;

    /**
     * 流程节点服务
     */
    @Autowired
    private IRProcessNodeService processNodeService;


    @Autowired
    private IBProcessTemplateService templateService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;




    @Autowired
    private IBMeetingService meetingService;


    /**
     * 添加会议
     *
     * @param saveMeetingDTO.processDTO 审批节点请求参数，包含节点ID和处理信息
     * @return 处理结果
     */
    @SatPermission(apiDesc = "添加会议", satellite = false)
    @PostMapping("/saveMeeting")
    public CommonResponse<?> saveMeeting(@RequestBody @Valid SaveMeetingDTO saveMeetingDTO) {
        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 添加会议
        return meetingService.saveMeeting(saveMeetingDTO, loginId);
    }

    /**
     * 查询指定日期的会议列表
     * @param saveMeetingDTO
     * @return
     */
    @SatPermission(apiDesc = "查询指定日期的会议列表", satellite = false)
    @PostMapping("/listAppointDateMeeting")
    public CommonResponse<List<MeetingVo>> listAppointDateMeeting(@RequestBody @Valid QueryAppointDateMeetingDTO saveMeetingDTO) {

        // 查询指定日期的会议列表
        List<BMeeting> meetingList = meetingService.lambdaQuery().select().eq(BMeeting::getId, saveMeetingDTO.getMeetingRoomId())
                .le(BMeeting::getStartTime, saveMeetingDTO.getAppointDate().atStartOfDay())
                .ge(BMeeting::getStartTime, saveMeetingDTO.getAppointDate().atTime(23,59,59,999))
                .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus()).list();
        // 转成MeetingVo
        if(CollectionUtil.isNotEmpty(meetingList)){
            // 获取用户基本信息映射，用于填充用户信息
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            List<MeetingVo> meetingVoList = meetingList.stream().map(bMeeting -> {
                UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(bMeeting.getPromoterUserId());
                String promoterUserName = Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
                MeetingVo meetingVo = new MeetingVo(bMeeting.getId(), bMeeting.getStartTime(), bMeeting.getEndTime(), bMeeting.getPromoterUserId(), bMeeting.getMeetingRoomId(), promoterUserName);
                return meetingVo;
            }).collect(Collectors.toList());
            return CommonResponse.success(meetingVoList);
        }
        return CommonResponse.success(Collections.emptyList());
    }

    /**
     * 查询详情
     */
    @SatPermission(apiDesc = "查询详情", satellite = false)
    @GetMapping("/detail/{id}")
    public CommonResponse<MeetingDetailVo> detail(@PathVariable("id") Long id) {
        BMeeting bMeeting = meetingService.getById(id);
        MeetingDetailVo meetingDetailVo = new MeetingDetailVo();
        meetingDetailVo.setBMeeting(bMeeting);
        return CommonResponse.success(meetingDetailVo);
    }

    @SatPermission(apiDesc = "取消会议", satellite = false)
    @PostMapping("/cancelMeeting/{id}")
    public CommonResponse<?> cancelMeeting(@PathVariable("id") Long id) {
        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 添加会议
        return meetingService.cancelMeeting(id, loginId);
    }

    /**
     * 会议管理 - 查询会议列表
     */
    @SatPermission(apiDesc = "会议管理 - 查询会议列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<MeetingPageVo>> listPage(QueryMeetingDTO queryDto) {

        // 检验参数
        CommonResponse<?> checkParams = queryDto.checkParams();
        if(!checkParams.isStatus()){
            return CommonResponse.validateError(checkParams.getMsg());
        }

        // 如果查询的是当前用户相关的会议，则设置当前用户ID
        if(queryDto.getWhetherAboutMe()){
            queryDto.setCurrentUserId(SpaceFusionStpUtil.getLoginId());
        }

        Page<MeetingPageVo> meetingPageVoPage = meetingService.listPage(queryDto);
        List<MeetingPageVo> records = meetingPageVoPage.getRecords();
        if(CollectionUtil.isNotEmpty(records)){
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            records.forEach(meetingPageVo -> {
                meetingPageVo.setMeetingType(MeetingTypeShowEnum.getType(meetingPageVo.getWhetherVideo(), meetingPageVo.getWhetherInSecret()));
                if(Objects.nonNull(meetingPageVo.getHostUserId())){
                    UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(meetingPageVo.getHostUserId());
                    meetingPageVo.setHostUserName(Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null);
                }
            });
        }
        return CommonResponse.success(meetingPageVoPage);
    }

}