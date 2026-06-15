package com.ht.cloud.service;

import com.ht.cloud.model.dto.meeting.LockPeriodDTO;
import com.ht.cloud.model.entity.BMeetingRoom;

/**
 * 单间会议室时间段锁定/解锁服务（独立Bean，保证REQUIRES_NEW事务生效）
 */
public interface IBMeetingRoomLockSingleService {

    /**
     * 锁定单间会议室时间段（独立事务）
     */
    void lockSingleRoom(BMeetingRoom meetingRoom, LockPeriodDTO dto, Long loginId);

    /**
     * 解锁单间会议室的所有时间段锁定（独立事务）
     */
    void unlockSingleRoom(BMeetingRoom meetingRoom, Long loginId);
}