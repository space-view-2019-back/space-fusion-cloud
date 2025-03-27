package com.ht.cloud.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.entity.RMeetingRoomDevice;
import com.ht.cloud.model.entity.SMeetingDeviceConfig;
import com.ht.cloud.model.vo.meeting.MeetingRoomDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRMeetingRoomDeviceService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.ISMeetingDeviceConfigService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.IPChecker;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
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


    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBMeetingRoomService meetingRoomService;

    @Autowired
    private IRMeetingRoomDeviceService meetingRoomDeviceService;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private ISMeetingDeviceConfigService meetingDeviceConfigService;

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
        if (Objects.nonNull(queryDto.getDeviceId())) {
            List<RMeetingRoomDevice> meetingRoomDeviceList = meetingRoomDeviceService.lambdaQuery().select().eq(RMeetingRoomDevice::getDeviceId, queryDto.getDeviceId()).list();
            if (CollectionUtil.isNotEmpty(meetingRoomDeviceList)) {
                List<Long> meetingRoomIdList = meetingRoomDeviceList.stream().map(RMeetingRoomDevice::getMeetingRoomId).collect(Collectors.toList());
                queryDto.setMeetingRoomIdList(meetingRoomIdList);
            }
        }


        Page<MeetingRoomVo> meetingRoomVoPage = meetingRoomService.listPage(queryDto);

        // 按照meetingRoomVoPage取出的会议室id获取开始时间是今天的会议记录
        List<MeetingRoomVo> records = meetingRoomVoPage.getRecords();
        if (CollectionUtil.isNotEmpty(records)) {
            // 获取用户基本信息映射，用于填充用户信息
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

            List<Long> resultRoomIds = records.stream().map(MeetingRoomVo::getId).collect(Collectors.toList());
            /**
             * le(BMeeting::getStartTime, endOfDay)：会议的开始时间在目标日期结束时间之前
             * ge(BMeeting::getEndTime, startOfDay)：会议的结束时间在目标日期开始时间之后
             * 这两个条件组合可覆盖以下三种跨天场景：
             * 会议从前一天开始到当天结束（跨1天）
             * 会议从当天开始到后一天结束（跨1天）
             * 会议时间完全包含目标日期（跨多天)
             */
            List<BMeeting> meetingList = meetingService.lambdaQuery().select().in(BMeeting::getId, resultRoomIds)
                    .le(BMeeting::getStartTime, LocalDate.now().atStartOfDay())
                    .ge(BMeeting::getStartTime, LocalDate.now().atTime(23,59,59,999))
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus()).list();
            Map<Long, List<MeetingVo>> roomIdMeetingListMap = new HashMap<>();
            if (CollectionUtil.isNotEmpty(meetingList)) {
                roomIdMeetingListMap.putAll(meetingList.stream().map(bMeeting -> {
                    UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(bMeeting.getPromoterUserId());
                    String promoterUserName = Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
                    MeetingVo meetingVo = new MeetingVo(bMeeting.getId(), bMeeting.getStartTime(), bMeeting.getEndTime(), bMeeting.getPromoterUserId(), bMeeting.getMeetingRoomId(), promoterUserName);
                    return meetingVo;
                }).collect(Collectors.groupingBy(MeetingVo::getMeetingRoomId)));
            }


            // 查询所有会议室关联的设备信息
            List<RMeetingRoomDevice> meetingRoomDeviceList = meetingRoomDeviceService.lambdaQuery().select().in(RMeetingRoomDevice::getMeetingRoomId, resultRoomIds).list();

            Map<Long, List<RMeetingRoomDevice>> rmeetingRoomDeviceListMap = new HashMap<>();

            Map<Long, String> deviceNameMap = new HashMap<>();
            if (CollectionUtil.isNotEmpty(meetingRoomDeviceList)) {
                Set<Long> deviceIds = meetingRoomDeviceList.stream().map(RMeetingRoomDevice::getDeviceId).collect(Collectors.toSet());
                List<SMeetingDeviceConfig> deviceList = meetingDeviceConfigService.lambdaQuery().select().in(SMeetingDeviceConfig::getId, deviceIds).list();

                if (CollectionUtil.isNotEmpty(deviceList)) {
                    // 设备id对应的设备名称
                    deviceNameMap.putAll(deviceList.stream().collect(Collectors.toMap(SMeetingDeviceConfig::getId, SMeetingDeviceConfig::getName)));
                }
                rmeetingRoomDeviceListMap.putAll(meetingRoomDeviceList.stream().collect(Collectors.groupingBy(RMeetingRoomDevice::getMeetingRoomId)));
            }

            // 处理 具体会议 和 名字
            records.forEach(meetingRoomVo -> {
                // 会议室对应会议数据
                meetingRoomVo.setMeetingVoList(roomIdMeetingListMap.get(meetingRoomVo.getId()));

                // 设备名称List
                meetingRoomVo.setMeetingRoomDeviceNames(JacksonUtil.toJsonString(rmeetingRoomDeviceListMap.getOrDefault(meetingRoomVo.getId(), new ArrayList<>()).stream().map(rMeetingRoomDevice -> {
                    return deviceNameMap.get(rMeetingRoomDevice.getDeviceId());
                }).filter(Objects::nonNull).collect(Collectors.toList())));

                // 责任人
                String responsibleUserIds = meetingRoomVo.getResponsibleUserIds();
                if (StrUtil.isNotBlank(responsibleUserIds)) {
                    List<Long> responsibleUserIdList = userIdsToList(responsibleUserIds);
                    if (CollectionUtil.isNotEmpty(responsibleUserIdList)) {
                        // 空格隔开
                        meetingRoomVo.setResponsibleUserNames(String.join(" ", responsibleUserIdList.stream().map(id -> {
                            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(id);
                            return Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
                        }).filter(Objects::nonNull).collect(Collectors.toList())));
                    }
                }

                // 审批人
                String applyUserIds = meetingRoomVo.getApplyUserIds();
                if (StrUtil.isNotBlank(applyUserIds)) {
                    List<Long> applyUserIdList = userIdsToList(applyUserIds);
                    if (CollectionUtil.isNotEmpty(applyUserIdList)) {
                        // 空格隔开
                        meetingRoomVo.setApplyUserNames(String.join(" ", applyUserIdList.stream().map(id -> {
                            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(id);
                            return Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
                        }).filter(Objects::nonNull).collect(Collectors.toList())));
                    }
                }

                // 抄送人
                String applyCopyUserIds = meetingRoomVo.getApplyCopyUserIds();
                if (StrUtil.isNotBlank(applyCopyUserIds)) {
                    List<Long> applyCopyUserIdList = userIdsToList(applyCopyUserIds);
                    if (CollectionUtil.isNotEmpty(applyCopyUserIdList)) {
                        // 空格隔开
                        meetingRoomVo.setApplyCopyUserNames(String.join(" ", applyCopyUserIdList.stream().map(id -> {
                            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(id);
                            return Objects.nonNull(userBasicInfoVo) ? userBasicInfoVo.getNickname() : null;
                        }).filter(Objects::nonNull).collect(Collectors.toList())));
                    }
                }
            });
        }
        return CommonResponse.success(meetingRoomVoPage);
    }


    private List<Long> userIdsToList(String userIds){
        return JacksonUtil.jsonToList(userIds, Long.class);
    }


    /**
     * 查询详情
     */
    @SatPermission(apiDesc = "查询详情", satellite = false)
    @GetMapping("/detail/{id}")
    public CommonResponse<MeetingRoomDetailVo> detail(@PathVariable("id") Long id) {
        BMeetingRoom meetingRoom = meetingRoomService.getById(id);
        MeetingRoomDetailVo meetingRoomDetailVo = new MeetingRoomDetailVo();
        meetingRoomDetailVo.setBMeetingRoom(meetingRoom);
        // 查询关联的设备id
        meetingRoomDetailVo.setMeetingRoomDeviceIds(meetingRoomDeviceService.lambdaQuery()
                .select(RMeetingRoomDevice::getDeviceId).eq(RMeetingRoomDevice::getMeetingRoomId, id)
                .list().stream().map(RMeetingRoomDevice::getDeviceId).collect(Collectors.toList()));
        return CommonResponse.success(meetingRoomDetailVo);
    }



}