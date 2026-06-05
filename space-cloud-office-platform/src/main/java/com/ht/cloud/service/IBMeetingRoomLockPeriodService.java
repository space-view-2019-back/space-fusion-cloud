package com.ht.cloud.service;

import com.ht.cloud.model.dto.meeting.LockPeriodDTO;
import com.ht.cloud.model.dto.meeting.QueryLockPeriodDTO;
import com.ht.cloud.model.entity.BMeetingRoomLockPeriod;
import com.ht.cloud.model.vo.meeting.MeetingRoomLockPeriodVo;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会议室时间段锁定表 服务类
 */
public interface IBMeetingRoomLockPeriodService extends IService<BMeetingRoomLockPeriod> {

    /**
     * 锁定会议室时间段
     */
    CommonResponse<?> lockPeriod(LockPeriodDTO dto);

    /**
     * 解锁会议室时间段（软删除单条），失败抛InvalidParamException
     */
    void unlockPeriod(Long id);

    /**
     * 一键解锁：逐个解除当前用户作为审批人的所有会议室的时间段锁定
     */
    CommonResponse<?> unlockAllByApprover();

    /**
     * 查询会议室时间段锁定列表（按时间范围交集查询）
     */
    CommonResponse<List<MeetingRoomLockPeriodVo>> listLockPeriods(QueryLockPeriodDTO dto);

    /**
     * 判断某会议室在指定时间段是否被锁定
     * 返回 true 表示被锁定（不可预定）
     */
    boolean isRoomLockedInPeriod(Long meetingRoomId, LocalDateTime startTime, LocalDateTime endTime);
}