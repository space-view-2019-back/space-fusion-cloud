package com.ht.cloud.timer;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ht.cloud.dao.mapper.BMeetingMapper;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
public class MeetingTimer {

    @Autowired
    private BMeetingMapper meetingMapper;

    @Autowired
    private IBProcessService processService;

    @Autowired
    private IBMeetingService meetingService;

    @Scheduled(cron = "0 * * * * ?") // 每分钟触发
    public void checkAndSendReminders() {
        LocalDateTime now = LocalDateTime.now();
        checkAndNotify(now, 5, MeetingWarnWayEnum.BEFORE_FIVE_MIN);
        checkAndNotify(now, 15, MeetingWarnWayEnum.BEFORE_FIFTEEN_MIN);
        checkAndNotify(now, 30, MeetingWarnWayEnum.BEFORE_THIRTY_MIN);
    }

    private void checkAndNotify(LocalDateTime now, int minutesBefore, MeetingWarnWayEnum warnWay) {
        // 计算时间窗口边界
        LocalDateTime windowStart = now.plusMinutes(minutesBefore);
        LocalDateTime windowEnd = now;

        // 方式1：使用 QueryWrapper 动态构建条件
        QueryWrapper<BMeeting> wrapper = new QueryWrapper<>();
        wrapper.between("start_time", windowEnd,windowStart)
                .eq("warn_way", warnWay)
                .eq("warn_notified", false)
                .last("FOR UPDATE SKIP LOCKED"); // 使用行锁防止重复处理
        List<BMeeting> meetings = meetingMapper.selectList(wrapper);

        if(CollectionUtil.isNotEmpty(meetings)){
            // 查询会议对应流程是否已经审批完，用in
            List<Long> meetingIds = meetings.stream().map(BMeeting::getId).collect(Collectors.toList());
            List<BProcess> processList = processService.lambdaQuery()
                    .in(BProcess::getRefId, meetingIds)
                    .eq(BProcess::getProcessStatus, ProcessStatusEnum.COMPLETED)
                    .list();
            if(CollectionUtil.isNotEmpty(processList)){
                Map<Long, BMeeting> meetingMap = meetings.stream().collect(Collectors.toMap(BMeeting::getId, e -> e));
                processList.forEach(bProcess -> {
                    try {
                        // 发送提醒
                        meetingService.sendWarnMeetingCard(bProcess, minutesBefore);
                        BMeeting meeting = meetingMap.get(bProcess.getRefId());
                        // 原子性更新状态
                        markAsNotified(meeting);
                    } catch (Exception e) {
                        log.error("提醒发送失败，会议ID：{}", bProcess.getRefId(), e);
                    }
                });
            }
        }


    }

    private void markAsNotified(BMeeting meeting) {
        UpdateWrapper<BMeeting> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("warn_notified", true)
                .eq("id", meeting.getId())
                .eq("warn_notified", false); // 乐观锁条件

        int affectedRows = meetingMapper.update(null, updateWrapper);
        if (affectedRows == 0) {
            log.warn("状态更新冲突，会议可能已被其他进程处理，会议ID：{}", meeting.getId());
        }
    }
}
