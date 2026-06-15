package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.meeting.LockPeriodDTO;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.BMeetingRoomLockPeriod;
import com.ht.cloud.service.IBMeetingRoomLockPeriodService;
import com.ht.cloud.service.IBMeetingRoomLockSingleService;
import com.ht.cloud.service.IBMeetingRoomService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 单间会议室时间段锁定服务实现（独立Bean，保证REQUIRES_NEW事务生效）
 */
@Service
public class BMeetingRoomLockSingleServiceImpl implements IBMeetingRoomLockSingleService {

    @Autowired
    private IBMeetingRoomLockPeriodService meetingRoomLockPeriodService;

    @Autowired
    private IBMeetingRoomService meetingRoomService;

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void lockSingleRoom(BMeetingRoom meetingRoom, LockPeriodDTO dto, Long loginId) {
        // 校验当前用户是否为审批人
        String applyUserIds = meetingRoom.getApplyUserIds();
        List<Long> applyUserIdList = JacksonUtil.jsonToList(applyUserIds, Long.class);
        if (CollectionUtil.isEmpty(applyUserIdList)) {
            throw new InvalidParamException(String.format("【%s】会议室没有审批人，无法锁定！", meetingRoom.getName()));
        }
        if (!applyUserIdList.contains(loginId)) {
            throw new InvalidParamException(String.format("当前登录人不是【%s】会议室的审批人，无法锁定！", meetingRoom.getName()));
        }

        // 校验时间段是否与已有锁定重叠
        long overlapCount = meetingRoomLockPeriodService.lambdaQuery()
                .eq(BMeetingRoomLockPeriod::getMeetingRoomId, meetingRoom.getId())
                .eq(BMeetingRoomLockPeriod::getDeleteFlag, false)
                .lt(BMeetingRoomLockPeriod::getLockStartTime, dto.getLockEndTime())
                .gt(BMeetingRoomLockPeriod::getLockEndTime, dto.getLockStartTime())
                .count();
        if (overlapCount > 0) {
            throw new InvalidParamException(String.format("【%s】会议室锁定时间段与已有锁定重叠！", meetingRoom.getName()));
        }

        // 构建锁定记录
        BMeetingRoomLockPeriod lockPeriod = new BMeetingRoomLockPeriod();
        lockPeriod.setMeetingRoomId(meetingRoom.getId());
        lockPeriod.setLockStartTime(dto.getLockStartTime());
        lockPeriod.setLockEndTime(dto.getLockEndTime());
        lockPeriod.setLockReason(dto.getLockReason());
        lockPeriod.setCreateUserId(loginId);
        lockPeriod.setCreateTime(LocalDateTime.now());
        lockPeriod.setDeleteFlag(false);

        try {
            boolean saved = meetingRoomLockPeriodService.save(lockPeriod);
            if (!saved) {
                throw new InvalidParamException(String.format("【%s】会议室时间段锁定失败！", meetingRoom.getName()));
            }
        } catch (DataIntegrityViolationException e) {
            throw new InvalidParamException(String.format("【%s】会议室锁定时间段与已有锁定重叠！", meetingRoom.getName()));
        }

        // 更新会议室periodLockSign为true
        boolean update = meetingRoomService.lambdaUpdate()
                .eq(BMeetingRoom::getId, meetingRoom.getId())
                .set(BMeetingRoom::getPeriodLockSign, true)
                .update();
        if (!update) {
            throw new InvalidParamException(String.format("【%s】会议室锁定时间段锁定标志更新失败！", meetingRoom.getName()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void unlockSingleRoom(BMeetingRoom meetingRoom, Long loginId) {
        // 校验当前用户是否为审批人
        String applyUserIds = meetingRoom.getApplyUserIds();
        List<Long> applyUserIdList = JacksonUtil.jsonToList(applyUserIds, Long.class);
        if (CollectionUtil.isEmpty(applyUserIdList) || !applyUserIdList.contains(loginId)) {
            throw new InvalidParamException(String.format("当前登录人不是【%s】会议室的审批人，无法解除锁定！", meetingRoom.getName()));
        }

        // 软删除该会议室的所有未删除锁定记录
        boolean updated = meetingRoomLockPeriodService.lambdaUpdate()
                .eq(BMeetingRoomLockPeriod::getMeetingRoomId, meetingRoom.getId())
                .eq(BMeetingRoomLockPeriod::getDeleteFlag, false)
                .set(BMeetingRoomLockPeriod::getDeleteFlag, true)
                .set(BMeetingRoomLockPeriod::getUpdateUserId, loginId)
                .set(BMeetingRoomLockPeriod::getUpdateTime, LocalDateTime.now())
                .update();
        if (!updated) {
            throw new InvalidParamException(String.format("【%s】会议室没有需要解除的锁定记录！", meetingRoom.getName()));
        }

        // 重置periodLockSign为false
        boolean update = meetingRoomService.lambdaUpdate()
                .eq(BMeetingRoom::getId, meetingRoom.getId())
                .set(BMeetingRoom::getPeriodLockSign, false)
                .update();
        if (!update) {
            throw new InvalidParamException(String.format("【%s】会议室锁定标志更新失败！", meetingRoom.getName()));
        }
    }
}