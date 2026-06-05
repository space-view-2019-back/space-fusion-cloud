package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingRoomLockTypeEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.model.dto.ding.DingRobotMessageDTO;
import com.ht.cloud.model.dto.meeting.LockMeetingDTO;
import com.ht.cloud.model.dto.meeting.LockPeriodDTO;
import com.ht.cloud.model.dto.meeting.MeetingRoomUpdateSortDTO;
import com.ht.cloud.model.dto.meeting.QueryLockPeriodDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.BMeetingRoomLockPeriod;
import com.ht.cloud.model.entity.RMeetingRoomDevice;
import com.ht.cloud.model.entity.SMeetingDeviceConfig;
import com.ht.cloud.model.vo.meeting.MeetingRoomDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomLockPeriodVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomSortInfoVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.ht.cloud.model.vo.meeting.MeetingVo;
import com.ht.cloud.service.IBMeetingRoomLockPeriodService;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IRMeetingRoomDeviceService;
import com.ht.cloud.service.ISMeetingDeviceConfigService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.Collator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 会议室管理控制器
 * 处理会议室增删改查
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "会议室管理")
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

    @Autowired
    private IBMeetingRoomLockPeriodService meetingRoomLockPeriodService;

    /**
     * 添加或更新会议室
     *
     * @param saveMeetingRoomDTO
     * @return 处理结果
     */
    @SatPermission(apiDesc = "添加或更新会议室")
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
     * @param queryDto
     * @return
     */
    @SatPermission(apiDesc = "分页查询会议室信息")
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
            List<Long> resultRoomIds = records.stream().sorted(Comparator.comparing(MeetingRoomVo::getName)).map(MeetingRoomVo::getId).collect(Collectors.toList());
            LocalDate today = LocalDate.now();
            LocalDateTime threeDaysStart = today.atStartOfDay(); // 今天00:00
            LocalDateTime threeDaysEnd = today.plusDays(2).atTime(23, 59, 59, 999999); // 后天23:59:59.999999

            List<BMeeting> meetingList = meetingService.lambdaQuery().select().in(BMeeting::getMeetingRoomId, resultRoomIds)
                    .le(BMeeting::getStartTime, threeDaysEnd) // 开始时间 <= 后天结束时间
                    .ge(BMeeting::getEndTime, threeDaysStart) // 结束时间 >= 今天开始时间
                    .ne(BMeeting::getStatus, MeetingStatusEnum.CANCEL.getStatus())
                    .ne(BMeeting::getStatus, MeetingStatusEnum.REJECT.getStatus()).list();
            Map<Long, List<MeetingVo>> roomIdMeetingListMap = new HashMap<>();
            if (CollectionUtil.isNotEmpty(meetingList)) {
                roomIdMeetingListMap.putAll(meetingList.stream().map(bMeeting -> {
                    MeetingVo meetingVo = new MeetingVo()
                            .setId(bMeeting.getId())
                            .setSubject(bMeeting.getSubject())
                            .setStartTime(bMeeting.getStartTime())
                            .setEndTime(bMeeting.getEndTime())
                            .setPromoterUserId(bMeeting.getPromoterUserId())
                            .setMeetingRoomId(bMeeting.getMeetingRoomId())
                            .setCollaboratorUserIds(bMeeting.getCollaboratorUserIds())
                            .setStatus(bMeeting.getStatus());
                    return meetingVo;
                }).collect(Collectors.groupingBy(MeetingVo::getMeetingRoomId)));
            }


            // 查询所有会议室关联的设备信息
            List<RMeetingRoomDevice> meetingRoomDeviceList = meetingRoomDeviceService.lambdaQuery().select().in(RMeetingRoomDevice::getMeetingRoomId, resultRoomIds).list();

            Map<Long, List<RMeetingRoomDevice>> rmeetingRoomDeviceListMap = new HashMap<>();

            if (CollectionUtil.isNotEmpty(meetingRoomDeviceList)) {
                rmeetingRoomDeviceListMap.putAll(meetingRoomDeviceList.stream().collect(Collectors.groupingBy(RMeetingRoomDevice::getMeetingRoomId)));
            }

            // 处理 具体会议 和 名字
            records.forEach(meetingRoomVo -> {
                List<MeetingVo> meetingVoList = roomIdMeetingListMap.getOrDefault(meetingRoomVo.getId(), new ArrayList<>());
                if(CollectionUtil.isNotEmpty(meetingVoList)){
                    // 按照开始时间增序
                    meetingVoList = meetingVoList.stream().sorted(Comparator.comparing(MeetingVo::getStartTime)).collect(Collectors.toList());
                }
                // 会议室对应会议数据
                meetingRoomVo.setMeetingVoList(meetingVoList);

                // 设备名称List
                meetingRoomVo.setMeetingRoomDeviceIds(JacksonUtil.toJsonString(rmeetingRoomDeviceListMap.getOrDefault(meetingRoomVo.getId(), new ArrayList<>()).stream().map(RMeetingRoomDevice::getDeviceId)
                        .filter(Objects::nonNull).collect(Collectors.toList())));

            });

        }
        return CommonResponse.success(meetingRoomVoPage);
    }




    /**
     * 查询详情
     */
    @SatPermission(apiDesc = "查询详情")
    @PostMapping("/detail")
    public CommonResponse<MeetingRoomDetailVo> detail(@RequestParam("id") Long id) {
        BMeetingRoom meetingRoom = meetingRoomService.getById(id);
        MeetingRoomDetailVo meetingRoomDetailVo = new MeetingRoomDetailVo();
        meetingRoomDetailVo.setBMeetingRoom(meetingRoom);
        // 查询关联的设备id
        meetingRoomDetailVo.setMeetingRoomDeviceIds(meetingRoomDeviceService.lambdaQuery()
                .select(RMeetingRoomDevice::getDeviceId).eq(RMeetingRoomDevice::getMeetingRoomId, id)
                .list().stream().map(RMeetingRoomDevice::getDeviceId).collect(Collectors.toList()));
        return CommonResponse.success(meetingRoomDetailVo);
    }

    /**
     * 一键锁会或者解锁
     */
    @SatPermission(apiDesc = "一键锁会或者解锁", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("/lockMeeting")
    public CommonResponse<?> lockMeeting(@Valid @RequestBody LockMeetingDTO lockMeetingDTO) {

        CommonResponse<?> validate = lockMeetingDTO.validate();
        if(!validate.isStatus()){
            return validate;
        }

        String lockMsg = lockMeetingDTO.getLockSign() ? "一键锁会" : "一键解锁";

        // 获取当前登录用户ID
        List<Long> meetingRoomIdList = lockMeetingDTO.getMeetingRoomIdList();

        // 查询多个会议室
        List<BMeetingRoom> meetingRoomList = null;
        if(MeetingRoomLockTypeEnum.LOCK_APPOINT_ROOM.equals(lockMeetingDTO.getLockType())){
            // 锁状态取反查询
            meetingRoomList = meetingRoomService.lambdaQuery().select().in(BMeetingRoom::getId, meetingRoomIdList).eq(BMeetingRoom::getLockSign, !lockMeetingDTO.getLockSign()).eq(BMeetingRoom::getDeleteFlag, false).list();
        } else if(MeetingRoomLockTypeEnum.LOCK_UNDER_NAME.equals(lockMeetingDTO.getLockType())){
            meetingRoomList = meetingRoomService.lambdaQuery().select().like(BMeetingRoom::getApplyUserIds, SpaceFusionStpUtil.getLoginId()).eq(BMeetingRoom::getLockSign, !lockMeetingDTO.getLockSign()).eq(BMeetingRoom::getDeleteFlag, false).list();
        } else {
            return CommonResponse.validateError("请选择正确的操作类型!");
        }

        if(CollectionUtil.isEmpty(meetingRoomList)){
            return CommonResponse.validateError(String.format("没有查询到相关需要操作的会议室！有可能会议室已被 %s !", lockMsg));
        }

        List<String> errors = new ArrayList<>();
//        List<String> successRoomNameList = new ArrayList<>();
        meetingRoomList.forEach(meetingRoom -> {
            try{
                // 如果原来是锁定了现在又去锁定，则不能锁定
                if (meetingRoom.getLockSign() != null && meetingRoom.getLockSign().equals(lockMeetingDTO.getLockSign())) {
                    // 使用String.fromat格式化
                    String msg = String.format("【%s】会议室状态与操作一致，请勿重复操作!", meetingRoom.getName());
                    log.error(msg);
                    // 继续执行
                    throw new InvalidParamException(msg);
                }

                if(meetingRoom.getDeleteFlag()){
                    String msg = String.format("【%s】会议室已被删除，不可锁!", meetingRoom.getName());
                    log.error(msg);
                    throw new InvalidParamException(msg);
                }
                // 查询当前登录用户是否为审批人
                String applyUserIds = meetingRoom.getApplyUserIds();
                List<Long> applyUserIdList = JacksonUtil.jsonToList(applyUserIds, Long.class);
                if (CollectionUtil.isEmpty(applyUserIdList)) {
                    // 使用String.fromat格式化
                    String msg = String.format("【%s】会议室没有审批人，无法操作!", meetingRoom.getName());
                    log.error(msg);
                    throw new InvalidParamException(msg);
                }
                if (applyUserIdList.contains(SpaceFusionStpUtil.getLoginId())) {
                    try {
                        // 更新sign
                        meetingRoom.setLockSign(lockMeetingDTO.getLockSign());
                        // lambda更新
                        boolean update = meetingRoomService.lambdaUpdate()
                                .eq(BMeetingRoom::getId, meetingRoom.getId())
                                .set(BMeetingRoom::getLockSign, lockMeetingDTO.getLockSign())
                                .set(BMeetingRoom::getUpdateTime, LocalDateTime.now())
                                .set(BMeetingRoom::getUpdateUserId, SpaceFusionStpUtil.getLoginId())
                                .update();
                        if (!update) {
                            // 使用String.fromat格式化
                            String msg = String.format("【%s】会议室 %s 失败，请重新选择操作!", meetingRoom.getName(), lockMsg);
                            throw new InvalidParamException(msg);
                        }
                    } catch (Exception e) {
                        // 使用String.fromat格式化
                        String msg = String.format("【%s】会议室 %s 失败，请重新选择操作!", meetingRoom.getName(), lockMsg);
                        log.error(msg);
                        throw new InvalidParamException(msg);
                    }

//                    successRoomNameList.add("["+meetingRoom.getName()+"]");

                } else {
                    // 使用String.fromat格式化
                    String msg = String.format(" 当前登录人不是【%s】会议室的审批人，无法操作!", meetingRoom.getName());
                    log.error(msg);
                    throw new InvalidParamException(msg);
                }
            } catch (InvalidParamException e){
                errors.add(e.getMessage());
            } catch (Exception e) {
                // 使用String.fromat格式化
                String msg = String.format("会议室【%s】存在部分系统异常，请联系管理员！", meetingRoom.getName());
                log.error(msg, e);
                errors.add(msg);
            }
        });
        String contentInput = lockMeetingDTO.getContent();
        String titleInput = lockMeetingDTO.getTitle();
        if(StrUtil.isNotBlank(titleInput) && StrUtil.isNotBlank(contentInput)) {
            try {
                // 钉钉通知
                ServiceUtil.instance.dingRobotNotifyThread.addData(new DingRobotMessageDTO(titleInput, contentInput));
            } catch (Exception e) {
                // 使用String.fromat格式化
                String msg = String.format("%s 钉钉通知，存在系统异常，请联系管理员！", contentInput);
                log.error(msg, e);
                errors.add(msg);
            }
        }

        if(CollectionUtil.isNotEmpty(errors)){
            String msgPrefix = errors.size() != meetingRoomList.size() ? "存在部分未" + lockMsg + "成功" : "全部" + lockMsg + "失败";
            return CommonResponse.validateError(msgPrefix + "，发现" + errors.size() + "处问题：\n" + String.join("\n", errors));
        }
        return CommonResponse.success();
    }

    /**
     * 锁定会议室时间段
     */
    @SatPermission(apiDesc = "锁定会议室时间段")
    @PostMapping("/lockPeriod")
    public CommonResponse<?> lockPeriod(@Valid @RequestBody LockPeriodDTO lockPeriodDTO) {
        return meetingRoomLockPeriodService.lockPeriod(lockPeriodDTO);
    }

    /**
     * 解锁会议室时间段
     */
    @SatPermission(apiDesc = "解锁会议室时间段")
    @PostMapping("/unlockPeriod")
    public CommonResponse<?> unlockPeriod(@RequestParam Long id) {
        meetingRoomLockPeriodService.unlockPeriod(id);
        return CommonResponse.success();
    }

    /**
     * 一键解锁：解除当前用户作为审批人的所有会议室的所有时间段锁定
     */
    @SatPermission(apiDesc = "一键解锁时间段锁定")
    @PostMapping("/unlockAllPeriod")
    public CommonResponse<?> unlockAllPeriod() {
        return meetingRoomLockPeriodService.unlockAllByApprover();
    }

    /**
     * 查询会议室时间段锁定列表（按时间范围交集查询）
     * meetingRoomId可选：不传查所有会议室，传则只查指定会议室
     */
    @SatPermission(apiDesc = "查询会议室时间段锁定列表")
    @PostMapping("/lockPeriods")
    public CommonResponse<List<MeetingRoomLockPeriodVo>> listLockPeriods(@Valid @RequestBody QueryLockPeriodDTO dto) {
        return meetingRoomLockPeriodService.listLockPeriods(dto);
    }

    /**
     * 删除会议室
     */
    @SatPermission(apiDesc = "删除会议室")
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestParam Long meetingRoomId) {
        BMeetingRoom meetingRoom = meetingRoomService.getById(meetingRoomId);
        if(Objects.isNull(meetingRoom)){
            return CommonResponse.error("会议室不存在！");
        }
        // 校验是否已被删除
        if(meetingRoom.getDeleteFlag()){
            return CommonResponse.error("会议室已被删除！");
        }
        boolean update = meetingRoomService.lambdaUpdate()
                .eq(BMeetingRoom::getId, meetingRoomId)
                .set(BMeetingRoom::getDeleteFlag, true)
                .set(BMeetingRoom::getUpdateTime, LocalDateTime.now())
                .set(BMeetingRoom::getUpdateUserId, SpaceFusionStpUtil.getLoginId()).update();
        if (!update) {
            return CommonResponse.error("会议室删除失败！");
        }
        return CommonResponse.success();
    }


    /**
     * 获取会议室排序信息
     * @return
     */
    @SatPermission(apiDesc = "获取会议室排序信息")
    @PostMapping("/getSortInfo")
    public CommonResponse<List<MeetingRoomSortInfoVo>> getMeetingRoomSortInfo() {
        List<MeetingRoomSortInfoVo> meetingRoomSortInfoList = new ArrayList<>();

        // 获取所有未删除会议室信息
        List<BMeetingRoom> meetingRoomList = meetingRoomService.lambdaQuery()
                .eq(BMeetingRoom::getDeleteFlag, false)
                .orderByDesc(BMeetingRoom::getSort)
                .list();

        if(CollectionUtil.isNotEmpty(meetingRoomList)){
            meetingRoomSortInfoList = meetingRoomList.stream().map(meetingRoom -> {
                MeetingRoomSortInfoVo meetingRoomSortInfo = new MeetingRoomSortInfoVo(meetingRoom.getId(), meetingRoom.getName(), meetingRoom.getSort());
                return meetingRoomSortInfo;
            }).collect(Collectors.toList());
        }
        return CommonResponse.success(meetingRoomSortInfoList);
    }

    /**
     * 批量重新排序
     * @param meetingRoomUpdateSortDTOList
     * @return
     */
    @SatPermission(apiDesc = "批量重新排序")
    @PostMapping("/batchSort")
    public CommonResponse<?> batchSort(@RequestBody @Valid List<MeetingRoomUpdateSortDTO> meetingRoomUpdateSortDTOList) {
        if(CollectionUtil.isEmpty(meetingRoomUpdateSortDTOList)){
            return CommonResponse.error("参数错误，List不能为空！");
        }
        // 检测id是否重复
        if(meetingRoomUpdateSortDTOList.stream().map(MeetingRoomUpdateSortDTO::getId).distinct().count() != meetingRoomUpdateSortDTOList.size()){
            return CommonResponse.error("id重复！");
        }
        // 检测sort是否重复
        if(meetingRoomUpdateSortDTOList.stream().map(MeetingRoomUpdateSortDTO::getSort).distinct().count() != meetingRoomUpdateSortDTOList.size()){
            return CommonResponse.error("sort重复！");
        }

        try {
            meetingRoomService.updateSort(meetingRoomUpdateSortDTOList);
        } catch (Exception e){
            return CommonResponse.error("批量排序失败，请重新排序保存！");
        }
        return CommonResponse.success();
    }


}