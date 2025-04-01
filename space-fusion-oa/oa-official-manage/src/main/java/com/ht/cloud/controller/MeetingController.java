package com.ht.cloud.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.validation.ValidationUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingTypeShowEnum;
import com.ht.cloud.enums.MeetingUnionDebugTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.dto.meeting.MeetingRoomUseInfoExcelReadDTO;
import com.ht.cloud.model.dto.meeting.QueryAppointDateMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingProcessDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.StartMeetingProcessDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.vo.meeting.MeetingDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRMeetingRoomDeviceService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ExcelUtils;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.javassist.expr.NewArray;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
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

    @Autowired
    private IBMeetingRoomService meetingRoomService;

    @Autowired
    private IDCustomDictService dictService;


    /**
     * 保存或更新会议草稿
     */
    @SatPermission(apiDesc = "保存或更新会议草稿", satellite = false)
    @PostMapping("/saveDraft")
    public CommonResponse<?> saveDraft(@RequestBody BMeeting meeting) {

        CommonResponse<?> checkLockMeeting = checkLockMeeting();
        if(!checkLockMeeting.isStatus()){
            return checkLockMeeting;
        }

        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 保存会议草稿
        return meetingService.saveDraft(meeting, loginId);
    }


    /**
     * 保存或更新会议，并发起流程
     *
     * @param saveMeetingDTO
     * @return 处理结果
     */
    @SatPermission(apiDesc = "保存或更新会议，并发起流程", satellite = false)
    @PostMapping("/saveMeeting")
    public CommonResponse<?> saveMeeting(@RequestBody @Valid SaveMeetingDTO saveMeetingDTO) {
        CommonResponse<?> checkLockMeeting = checkLockMeeting();
        if(!checkLockMeeting.isStatus()){
            return checkLockMeeting;
        }

        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 添加会议
        return meetingService.saveMeeting(saveMeetingDTO, loginId);
    }


/*    @SatPermission(apiDesc = "直接发起会议流程", satellite = false)
    @PostMapping("/startMeetingProcess")
    public CommonResponse<?> startMeetingProcess(@RequestBody @Valid StartMeetingProcessDTO startMeetingProcessDTO) {
        return meetingService.startMeetingProcess(startMeetingProcessDTO, SpaceFusionStpUtil.getLoginId());
    }*/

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
            List<MeetingVo> meetingVoList = meetingList.stream().map(bMeeting -> {
                MeetingVo meetingVo = new MeetingVo(bMeeting.getId(), bMeeting.getStartTime(), bMeeting.getEndTime(), bMeeting.getPromoterUserId(), bMeeting.getMeetingRoomId());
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

    /**
     * 取消会议
     */
    @SatPermission(apiDesc = "取消会议", satellite = false)
    @PostMapping("/cancelMeeting/{id}")
    public CommonResponse<?> cancelMeeting(@PathVariable("id") Long id) {
        CommonResponse<?> checkLockMeeting = checkLockMeeting();
        if(!checkLockMeeting.isStatus()){
            return checkLockMeeting;
        }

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
    public CommonResponse<Page<MeetingPageVo>> listPage(@RequestBody QueryMeetingDTO queryDto) {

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
            records.forEach(meetingPageVo -> {
                meetingPageVo.setMeetingType(MeetingTypeShowEnum.getType(meetingPageVo.getWhetherVideo(), meetingPageVo.getWhetherInSecret()));
            });
        }

        return CommonResponse.success(meetingPageVoPage);
    }

   /* *//**
     * 导入会议室使用情况
     *//*
    @SatPermission(apiDesc = "导入会议室使用情况", satellite = false)
    @PostMapping("/importMeetingRoomUse")
    public CommonResponse<?> importMeetingRoomUse(@RequestParam("file") MultipartFile file){

        CommonResponse<?> checkLockMeeting = checkLockMeeting();
        if(!checkLockMeeting.isStatus()){
            return checkLockMeeting;
        }

        try (InputStream inputStream = file.getInputStream(); // 自动关闭流
             ExcelReader reader = ExcelUtil.getReader(inputStream)) { // 使用try-with-resources
            List<MeetingRoomUseInfoExcelReadDTO> dataList = null;
                    ExcelUtils.readerSheetData(
                    reader,
                    "会议室使用情况表",  // 实际sheet名称
                    MeetingRoomUseInfoExcelReadDTO.class
            );
            // 数据校验
            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.validateError("Excel文件中没有有效数据");
            }

            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            // 转换userBasicInfoVoMap获取人名对应的userId
            List<UserBasicInfoVo> userBasicInfoVoList = userBasicInfoVoMap.entrySet().stream().map(entry -> entry.getValue()).collect(Collectors.toList());
            Map<String, Long> userNameToIdMap = userBasicInfoVoList.stream().collect(Collectors.toMap(UserBasicInfoVo::getNickname, UserBasicInfoVo::getId));

            List<String> errors = new ArrayList<>();

            AtomicInteger rowCounter = new AtomicInteger(2); // 从数据行开始计

            // 收集会议室名称
            Set<String> roomNameSet = new HashSet<>();

            // 解析数据
            dataList.forEach(data -> {
                int row = rowCounter.getAndIncrement();
                roomNameSet.add(data.getMeetingRoom());
                try {
                    // 校验进来的数据
                    data.checkParamsWithRow(row);
                    // 检验用户在系统是否存在
                    if (StrUtil.isNotBlank(data.getBooker())) {
                        if (!userNameToIdMap.containsKey(Long.valueOf(data.getBooker()))) {
                            throw new RuntimeException("第" + row + "行：用户" + data.getBooker() + "不存在");
                        }
                    }
                    if (StrUtil.isNotBlank(data.getExternalHost())) {
                        if (!userNameToIdMap.containsKey(Long.valueOf(data.getExternalHost()))) {
                            throw new RuntimeException("第" + row + "行：用户" + data.getExternalHost() + "不存在");
                        }
                    }
                    if (StrUtil.isNotBlank(data.getHost())) {
                        if (!userNameToIdMap.containsKey(Long.valueOf(data.getHost()))) {
                            throw new RuntimeException("第" + row + "行：用户" + data.getHost() + "不存在");
                        }
                    }
                    // 校验外部参会人逗号隔开的字符串
                    if (StrUtil.isNotBlank(data.getExternalParticipants())) {
                        String[] externalParticipants = data.getExternalParticipants().split("、");
                        for (String externalParticipant : externalParticipants) {
                            if (!userNameToIdMap.containsKey(Long.valueOf(externalParticipant))) {
                                throw new RuntimeException("第" + row + "行：用户" + externalParticipant + "不存在");
                            }
                        }
                    }
                    // 校验参会人逗号隔开的字符串
                    if (StrUtil.isNotBlank(data.getParticipants())) {
                        String[] participants = data.getParticipants().split("、");
                        for (String participant : participants) {
                            if (!userNameToIdMap.containsKey(Long.valueOf(participant))) {
                                throw new RuntimeException("第" + row + "行：用户" + participant + "不存在");
                            }
                        }
                    }
                } catch (RuntimeException e) {
                    errors.add(e.getMessage());
                }
            });
            if (!errors.isEmpty()) {
                throw new RuntimeException("发现" + errors.size() + "处错误：\n" + String.join("\n", errors));
            }
            // 根据roomNameSet查询会议室信息
            List<BMeetingRoom> meetingRoomList = meetingRoomService.lambdaQuery().select().in(BMeetingRoom::getName, roomNameSet).list();
            if (CollectionUtil.isEmpty(meetingRoomList)) {
                return CommonResponse.validateError("Excel文件中的会议室名称全都对不上");
            }
            // 会议室信息转换成会议室名字对应id的Map
            Map<String, Long> roomNameToIdMap = meetingRoomList.stream().collect(Collectors.toMap(BMeetingRoom::getName, BMeetingRoom::getId));
            AtomicInteger rowCounter2 = new AtomicInteger(2);

            dataList.forEach(data -> {
                int row2 = rowCounter2.getAndIncrement();
                // 校验会议室名称是否存在
                try {
                    if (!roomNameToIdMap.containsKey(Long.valueOf(data.getMeetingRoom()))) {
                        throw new RuntimeException("第" + row2 + "行：会议室" + data.getMeetingRoom() + "不存在");
                    }
                } catch (RuntimeException e) {
                    errors.add(e.getMessage());
                }
            });
            if (!errors.isEmpty()) {
                throw new RuntimeException("发现" + errors.size() + "处错误：\n" + String.join("\n", errors));
            }

            AtomicInteger rowCounter3 = new AtomicInteger(2);
            dataList.forEach(data -> {
                int row3 = rowCounter3.getAndIncrement();
                // 组装数据
                SaveMeetingDTO saveMeetingDTO = new SaveMeetingDTO();
                String meetingDate = data.getMeetingDate();
                String meetingTime = data.getMeetingTime();
                // meetingTime按照-取出开始和结束时间
                String[] meetingTimeArr = meetingTime.split("-");
                String startTimeStr = meetingDate + " " + meetingTimeArr[0];
                String endTimeStr = meetingDate + " " + meetingTimeArr[1];
                saveMeetingDTO.setStartTime(LocalDateTime.parse(startTimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                saveMeetingDTO.setEndTime(LocalDateTime.parse(endTimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));

                saveMeetingDTO.setSubject(data.getMeetingSubject());
                saveMeetingDTO.setMeetingRoomId(roomNameToIdMap.get(Long.valueOf(data.getMeetingRoom())));

                saveMeetingDTO.setWhetherNoPaper(data.getPaperless());

                saveMeetingDTO.setHostUserId(Long.valueOf(data.getHost()));

                saveMeetingDTO.setMeetingJoinUserIdsList(Arrays.stream(data.getParticipants().split("、")).map(Long::valueOf).collect(Collectors.toList()));

                saveMeetingDTO.setTopic(data.getTopic());


                saveMeetingDTO.setWhetherInSecret(data.getConfidential());

                saveMeetingDTO.setWhetherVideo(data.getVideoConference());

                saveMeetingDTO.setWhetherReportApply(data.getApproved());

                saveMeetingDTO.setWhetherDoubleStream(false);
                saveMeetingDTO.setWhetherSuperiorLeadersVisit(false);
                saveMeetingDTO.setUnionDebugType(MeetingUnionDebugTypeEnum.NO_RECORD);
                saveMeetingDTO.setUnionDebugInfo(null);
                saveMeetingDTO.setCollaboratorUserIds(JacksonUtil.toJsonString(new ArrayList<>()));
                saveMeetingDTO.setApplyCopyUserIds(JacksonUtil.toJsonString(new ArrayList<>()));
                saveMeetingDTO.setNotifyWay(MeetingNotifyWayEnum.DINGDING);
                saveMeetingDTO.setWarnWays(JacksonUtil.toJsonString(Arrays.asList(MeetingWarnWayEnum.BEFORE_FIFTEEN_MIN.getType())));

                // 外部参会人
                if(StrUtil.isNotBlank(data.getExternalParticipants())){
                    String[] externalParticipants = data.getExternalParticipants().split("、");
                    List<Long> userIdList = new ArrayList<>();
                    for (String externalParticipant : externalParticipants) {
                        Long userId = userNameToIdMap.get(Long.valueOf(externalParticipant));
                        userIdList.add(userId);
                    }
                }

                Set<ConstraintViolation<SaveMeetingProcessDTO>> validate = ValidationUtil.validate(saveMeetingDTO.getProcessDTO());
                if(validate.size() > 0){
                    List<String> list = validate.stream().map(ConstraintViolation::getMessage).toList();
                    errors.add("第" + row3 + "行：" + list);
                } else {
                    // 调用业务处理方法
                    CommonResponse<?> commonResponse = meetingService.saveMeeting(saveMeetingDTO, Long.valueOf(data.getBooker()));
                    if (!commonResponse.isStatus()) {
                        errors.add("第" + row3 + "行：" + commonResponse.getMsg());
                    }
                }
            });
            if (!errors.isEmpty()) {
                throw new RuntimeException("发现" + errors.size() + "处错误：\n" + String.join("\n", errors));
            }
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
        return CommonResponse.success();
    }*/

    /**
     * 一键锁会
     */
    @SatPermission(apiDesc = "一键锁会", satellite = false)
    @PostMapping("/lockMeeting")
    public CommonResponse<?> lockMeeting() {
        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();
        String allowLockMeetingDingId = dictService.getValue("AllowLockMeetingDingId");
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(loginId);
        if(!userBasicInfoVo.getDingId().equals(allowLockMeetingDingId)){
            return CommonResponse.validateError("无权限！");
        }
        dictService.setValue("LockMeeting","true");
        return CommonResponse.success();
    }

    /**
     * 一键解锁会议
     */
    @SatPermission(apiDesc = "一键解锁会议", satellite = false)
    @PostMapping("/unlockMeeting")
    public CommonResponse<?> unlockMeeting() {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        String allowLockMeetingDingId = dictService.getValue("AllowLockMeetingDingId");
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(loginId);
        if(!userBasicInfoVo.getDingId().equals(allowLockMeetingDingId)){
            return CommonResponse.validateError("无权限！");
        }
        dictService.setValue("LockMeeting","false");
        return CommonResponse.success();
    }


    private CommonResponse<?> checkLockMeeting() {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        String lockMeeting = dictService.getValue("LockMeeting");
        if(lockMeeting.equals("true")){
            String allowLockMeetingDingId = dictService.getValue("AllowLockMeetingDingId");
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(loginId);
            if(userBasicInfoVo.getDingId().equals(allowLockMeetingDingId)){
                return CommonResponse.success();
            }
            return CommonResponse.validateError("已锁会！");
        }
        return CommonResponse.validateError("已锁会！");
    }


}