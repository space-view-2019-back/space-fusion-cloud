package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BMeetingRoomLockPeriodMapper;
import com.ht.cloud.model.dto.ding.DingRobotMessageDTO;
import com.ht.cloud.model.dto.meeting.LockPeriodDTO;
import com.ht.cloud.model.dto.meeting.QueryLockPeriodDTO;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.BMeetingRoomLockPeriod;
import com.ht.cloud.model.vo.meeting.MeetingRoomLockPeriodVo;
import com.ht.cloud.service.IBMeetingRoomLockPeriodService;
import com.ht.cloud.service.IBMeetingRoomLockSingleService;
import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 会议室时间段锁定表 服务实现类
 */
@Service
public class BMeetingRoomLockPeriodServiceImpl extends ServiceImpl<BMeetingRoomLockPeriodMapper, BMeetingRoomLockPeriod> implements IBMeetingRoomLockPeriodService {

    @Autowired
    private IBMeetingRoomService meetingRoomService;

    @Autowired
    private IBMeetingRoomLockSingleService meetingRoomLockSingleService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public CommonResponse<?> lockPeriod(LockPeriodDTO dto) {
        CommonResponse<?> validate = dto.validate();
        if (!validate.isStatus()) {
            return validate;
        }

        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 自动查询当前用户作为审批人的所有会议室
        List<BMeetingRoom> meetingRoomList = meetingRoomService.lambdaQuery()
                .like(BMeetingRoom::getApplyUserIds, loginId)
                .eq(BMeetingRoom::getDeleteFlag, false)
                .list();

        if (CollectionUtil.isEmpty(meetingRoomList)) {
            return CommonResponse.validateError("没有查询到您作为审批人的会议室！");
        }

        List<String> errors = new ArrayList<>();

        for (BMeetingRoom meetingRoom : meetingRoomList) {
            try {
                meetingRoomLockSingleService.lockSingleRoom(meetingRoom, dto, loginId);
            } catch (InvalidParamException e) {
                errors.add(e.getMessage());
            } catch (Exception e) {
                String msg = String.format("会议室【%s】存在系统异常，请联系管理员！", meetingRoom.getName());
                log.error(msg, e);
                errors.add(msg);
            }
        }

        // 钉钉通知
        if (StrUtil.isNotBlank(dto.getTitle()) && StrUtil.isNotBlank(dto.getContent())) {
            try {
                ServiceUtil.instance.dingRobotNotifyThread.addData(new DingRobotMessageDTO(dto.getTitle(), dto.getContent()));
            } catch (Exception e) {
                log.error("时间段锁定钉钉通知异常", e);
            }
        }

        if (CollectionUtil.isNotEmpty(errors)) {
            String msgPrefix = errors.size() != meetingRoomList.size() ? "存在部分未锁定成功" : "全部锁定失败";
            return CommonResponse.validateError(msgPrefix + "，发现" + errors.size() + "处问题：\n" + String.join("\n", errors));
        }

        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unlockPeriod(Long id) {
        BMeetingRoomLockPeriod lockPeriod = this.lambdaQuery()
                .eq(BMeetingRoomLockPeriod::getId, id)
                .eq(BMeetingRoomLockPeriod::getDeleteFlag, false)
                .one();
        if (lockPeriod == null) {
            throw new InvalidParamException("锁定记录不存在或已解除！");
        }

        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 校验当前用户是否为该会议室审批人
        BMeetingRoom meetingRoom = meetingRoomService.lambdaQuery()
                .eq(BMeetingRoom::getId, lockPeriod.getMeetingRoomId())
                .eq(BMeetingRoom::getDeleteFlag, false)
                .one();
        if (meetingRoom == null) {
            throw new InvalidParamException("会议室不存在或已被删除！");
        }

        List<Long> applyUserIdList = JacksonUtil.jsonToList(meetingRoom.getApplyUserIds(), Long.class);
        if (CollectionUtil.isEmpty(applyUserIdList) || !applyUserIdList.contains(loginId)) {
            throw new InvalidParamException("当前登录人不是该会议室的审批人，无法解除锁定！");
        }

        // 软删除
        boolean updated = this.lambdaUpdate()
                .eq(BMeetingRoomLockPeriod::getId, id)
                .set(BMeetingRoomLockPeriod::getDeleteFlag, true)
                .set(BMeetingRoomLockPeriod::getUpdateUserId, loginId)
                .set(BMeetingRoomLockPeriod::getUpdateTime, LocalDateTime.now())
                .update();
        if (!updated) {
            throw new InvalidParamException("解除锁定失败，请重试！");
        }

        // 检查该会议室是否还有其他锁定记录，没有则重置periodLockSign为false
        long remainingCount = this.lambdaQuery()
                .eq(BMeetingRoomLockPeriod::getMeetingRoomId, lockPeriod.getMeetingRoomId())
                .eq(BMeetingRoomLockPeriod::getDeleteFlag, false)
                .count();
        if (remainingCount == 0) {
            boolean update = meetingRoomService.lambdaUpdate()
                    .eq(BMeetingRoom::getId, lockPeriod.getMeetingRoomId())
                    .set(BMeetingRoom::getPeriodLockSign, false)
                    .update();
            if (!update) {
                throw new InvalidParamException("会议室锁定标志更新失败！");
            }
        }
    }

    @Override
    public CommonResponse<?> unlockAllByApprover() {
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 查询当前用户作为审批人的所有会议室
        List<BMeetingRoom> approverRooms = meetingRoomService.lambdaQuery()
                .like(BMeetingRoom::getApplyUserIds, loginId)
                .eq(BMeetingRoom::getDeleteFlag, false)
                .list();
        if (CollectionUtil.isEmpty(approverRooms)) {
            return CommonResponse.validateError("没有查询到您作为审批人的会议室！");
        }

        List<String> errors = new ArrayList<>();

        for (BMeetingRoom meetingRoom : approverRooms) {
            try {
                meetingRoomLockSingleService.unlockSingleRoom(meetingRoom, loginId);
            } catch (InvalidParamException e) {
                errors.add(e.getMessage());
            } catch (Exception e) {
                String msg = String.format("会议室【%s】解锁存在系统异常，请联系管理员！", meetingRoom.getName());
                log.error(msg, e);
                errors.add(msg);
            }
        }

        if (CollectionUtil.isNotEmpty(errors)) {
            String msgPrefix = errors.size() != approverRooms.size() ? "存在部分未解锁成功" : "全部解锁失败";
            return CommonResponse.validateError(msgPrefix + "，发现" + errors.size() + "处问题：\n" + String.join("\n", errors));
        }

        return CommonResponse.success();
    }

    @Override
    public CommonResponse<List<MeetingRoomLockPeriodVo>> listLockPeriods(QueryLockPeriodDTO dto) {
        LambdaQueryChainWrapper<BMeetingRoomLockPeriod> query = this.lambdaQuery()
                .eq(BMeetingRoomLockPeriod::getDeleteFlag, false)
                .lt(BMeetingRoomLockPeriod::getLockStartTime, dto.getEndTime())
                .gt(BMeetingRoomLockPeriod::getLockEndTime, dto.getStartTime());
        if (CollectionUtil.isNotEmpty(dto.getMeetingRoomIdList())) {
            query.in(BMeetingRoomLockPeriod::getMeetingRoomId, dto.getMeetingRoomIdList());
        }
        List<BMeetingRoomLockPeriod> lockPeriods = query
                .orderByAsc(BMeetingRoomLockPeriod::getMeetingRoomId)
                .orderByAsc(BMeetingRoomLockPeriod::getLockStartTime)
                .list();

        if (CollectionUtil.isEmpty(lockPeriods)) {
            return CommonResponse.success(new ArrayList<>());
        }

        Map<Long, UserBasicInfoVo> userMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        List<Long> roomIds = lockPeriods.stream()
                .map(BMeetingRoomLockPeriod::getMeetingRoomId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, BMeetingRoom> roomMap = meetingRoomService.lambdaQuery()
                .in(BMeetingRoom::getId, roomIds)
                .eq(BMeetingRoom::getDeleteFlag, false)
                .list().stream()
                .collect(Collectors.toMap(BMeetingRoom::getId, r -> r));

        List<MeetingRoomLockPeriodVo> voList = lockPeriods.stream().map(lp -> {
            MeetingRoomLockPeriodVo vo = new MeetingRoomLockPeriodVo();
            vo.setId(lp.getId());
            vo.setMeetingRoomId(lp.getMeetingRoomId());
            BMeetingRoom room = roomMap.get(lp.getMeetingRoomId());
            vo.setMeetingRoomName(room != null ? room.getName() : null);
            vo.setLockStartTime(lp.getLockStartTime());
            vo.setLockEndTime(lp.getLockEndTime());
            vo.setLockReason(lp.getLockReason());
            vo.setCreateUserId(lp.getCreateUserId());
            vo.setCreateTime(lp.getCreateTime());
            UserBasicInfoVo userInfo = userMap.get(lp.getCreateUserId());
            vo.setCreateUserName(userInfo != null ? userInfo.getNickname() : null);
            return vo;
        }).collect(Collectors.toList());

        return CommonResponse.success(voList);
    }

    @Override
    public boolean isRoomLockedInPeriod(Long meetingRoomId, LocalDateTime startTime, LocalDateTime endTime) {
        long count = this.lambdaQuery()
                .eq(BMeetingRoomLockPeriod::getMeetingRoomId, meetingRoomId)
                .eq(BMeetingRoomLockPeriod::getDeleteFlag, false)
                .lt(BMeetingRoomLockPeriod::getLockStartTime, endTime)
                .gt(BMeetingRoomLockPeriod::getLockEndTime, startTime)
                .count();
        return count > 0;
    }
}