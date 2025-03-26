package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.entity.RMeetingRoomDevice;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRMeetingRoomDeviceService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.IPChecker;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 会议室管理控制器
 * 处理会议室增删改查
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "会议室管理", satellite = false)
@RequestMapping("/meetingRoom")
public class MeetingRoomController {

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
    private IBMeetingRoomService meetingRoomService;

    @Autowired
    private IRMeetingRoomDeviceService meetingRoomDeviceService;

    @Autowired
    private IBMeetingService meetingService;

    /**
     * 添加会议室
     *
     * @param saveMeetingRoomDTO 审批节点请求参数，包含节点ID和处理信息
     * @return 处理结果
     */
    @SatPermission(apiDesc = "添加或更新会议室", satellite = false)
    @PostMapping("/saveMeetingRoom")
    public CommonResponse<?> saveMeetingRoom(@RequestBody @Valid SaveMeetingRoomDTO saveMeetingRoomDTO) {
        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 添加会议室
        return meetingRoomService.saveMeetingRoom(saveMeetingRoomDTO, loginId);
    }


    /**
     * 分页查询会议室信息
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页后的流程信息列表
     */
    @SatPermission(apiDesc = "会议室查询-分页", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<MeetingRoomVo>> listPage(@RequestBody @Valid QueryMeetingRoomDTO queryDto) {

        // 查询设备id关联的会议室
        if(Objects.nonNull(queryDto.getDeviceId())){
            List<RMeetingRoomDevice> meetingRoomDeviceList = meetingRoomDeviceService.lambdaQuery().select().eq(RMeetingRoomDevice::getDeviceId, queryDto.getDeviceId()).list();
            if(CollectionUtil.isNotEmpty(meetingRoomDeviceList)){
                List<Long> meetingRoomIdList = meetingRoomDeviceList.stream().map(RMeetingRoomDevice::getMeetingRoomId).collect(Collectors.toList());
                queryDto.setMeetingRoomIdList(meetingRoomIdList);
            }
        }

        Page<MeetingRoomVo> meetingRoomVoPage = meetingRoomService.listPage(queryDto);
        // 按照meetingRoomVoPage取出的会议室id获取开始时间是今天的会议记录
        List<MeetingRoomVo> records = meetingRoomVoPage.getRecords();
        if(CollectionUtil.isNotEmpty(records)){
            List<Long> resultRoomIds = records.stream().map(MeetingRoomVo::getId).collect(Collectors.toList());
            List<BMeeting> meetingList = meetingService.lambdaQuery().select().in(BMeeting::getId, resultRoomIds)
                    .gt(BMeeting::getStartTime, LocalDateTime.now().toLocalDate().atStartOfDay())   // 大于今天的开始时间
                    .lt(BMeeting::getStartTime, LocalDateTime.now().toLocalDate().plusDays(1).atStartOfDay()).list();// 小于明天的开始时间
            if(CollectionUtil.isNotEmpty(meetingList)){
                // 获取用户基本信息映射，用于填充提交人信息
                Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
                Map<Long, List<MeetingVo>> roomIdMeetingListMap = meetingList.stream().map(bMeeting -> {
                    UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(bMeeting.getPromoterUserId());
                    String promoterUserName = Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
                    MeetingVo meetingVo = new MeetingVo(bMeeting.getId(), bMeeting.getStartTime(), bMeeting.getEndTime(), bMeeting.getPromoterUserId(), bMeeting.getMeetingRoomId(), promoterUserName);
                    return meetingVo;
                }).collect(Collectors.groupingBy(MeetingVo::getMeetingRoomId));
                records.forEach(meetingRoomVo -> {
                    meetingRoomVo.setMeetingVoList(roomIdMeetingListMap.get(meetingRoomVo.getId()));
                });
            }
        }

        return CommonResponse.success(meetingRoomVoPage);
    }



}