package com.ht.cloud.timer;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ht.cloud.dao.mapper.BMeetingMapper;
import com.ht.cloud.dao.mapper.RMeetingWarnTimeMapper;
import com.ht.cloud.enums.MeetingWarnStatusEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.RMeetingWarnTime;
import com.ht.cloud.model.entity.RProcessNode;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IRProcessNodeService;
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

/*    @Autowired
    private RMeetingWarnTimeMapper meetingWarnTimeMapper;

    @Autowired
    private IBProcessService processService;

    @Autowired
    private IBMeetingService meetingService;*/

    @Autowired
    private BMeetingMapper meetingMapper;

    @Autowired
    private IRProcessNodeService processNodeService;

    /**
     * 查询超过三十分钟扔未处理的会议结束节点，并且提交节点
     */
    @Scheduled(cron = "0 * * * * ?")
    public void checkAndProcessMeetingEndNode() {
        List<RProcessNode> meetingEndNoConfirmNodeList = meetingMapper.findMeetingEndNoConfirmNodeList();
        if (CollectionUtil.isNotEmpty(meetingEndNoConfirmNodeList)) {
            meetingEndNoConfirmNodeList.forEach(meetingEndNoConfirmNode -> {
                ApplyProcessNodeDTO applyProcessNodeDTO = new ApplyProcessNodeDTO();
                applyProcessNodeDTO.setNodeId(meetingEndNoConfirmNode.getId());
                applyProcessNodeDTO.setProcessStatus(ProcessStatusEnum.COMPLETED);
                applyProcessNodeDTO.setLoginId(meetingEndNoConfirmNode.getHandleBy());
                applyProcessNodeDTO.setDescription("已闭会超过30分钟，系统自动通过");
                try {
                    processNodeService.applyNode(applyProcessNodeDTO);
                } catch (Exception e) {
                    log.error("定时任务-超时会议-会议结束节点审批失败，节点ID：{}", meetingEndNoConfirmNode.getId(), e);
                }
            });
        }
    }




//    @Scheduled(cron = "0 * * * * ?") // 每分钟触发
/*    public void checkAndSendReminders() {
        checkAndNotify();
    }

    private void checkAndNotify() {
        // 方式1：使用 QueryWrapper 动态构建条件
        QueryWrapper<RMeetingWarnTime> wrapper = new QueryWrapper<>();
        wrapper.le("warn_time", LocalDateTime.now())
                .eq("status", MeetingWarnStatusEnum.PENDING)
                .last("FOR UPDATE SKIP LOCKED"); // 使用行锁防止重复处理
        List<RMeetingWarnTime> meetingWarnTimeList = meetingWarnTimeMapper.selectList(wrapper);

        if(CollectionUtil.isNotEmpty(meetingWarnTimeList)){
            // 查询会议对应流程是否已经审批完，用in
            List<Long> meetingIds = meetingWarnTimeList.stream().map(RMeetingWarnTime::getMeetingId).collect(Collectors.toList());
            List<BProcess> processList = processService.lambdaQuery()
                    .in(BProcess::getRefId, meetingIds)
                    .eq(BProcess::getProcessStatus, ProcessStatusEnum.COMPLETED)
                    .list();
            if(CollectionUtil.isNotEmpty(processList)){
                Map<Long, List<RMeetingWarnTime>> meetingWarnTimeMap = meetingWarnTimeList.stream().collect(Collectors.groupingBy(RMeetingWarnTime::getMeetingId));
                processList.forEach(bProcess -> {
                    try {
                        List<RMeetingWarnTime> meetingWarnTimeListIn = meetingWarnTimeMap.get(bProcess.getRefId());
                        if(CollectionUtil.isNotEmpty(meetingWarnTimeListIn)){
                            meetingWarnTimeListIn.forEach(meetingWarnTime -> {
                                try {
                                    UpdateWrapper<RMeetingWarnTime> processingWrapper = new UpdateWrapper<>();
                                    processingWrapper.set("status", MeetingWarnStatusEnum.PROCESSING)
                                            .eq("id", meetingWarnTime.getId())
                                            .eq("status", MeetingWarnStatusEnum.PENDING);
                                    int affectedRows = meetingWarnTimeMapper.update(null, processingWrapper);
                                    if (affectedRows == 0) {
                                        log.warn("状态更新PROCESSING冲突，会议通知时间可能已被其他进程处理，会议提醒时间表ID：{}", meetingWarnTime.getId());
                                    }
                                    // 发送提醒
                                    meetingService.sendWarnMeetingCard(bProcess, meetingWarnTime.getWarnWay().getMsgContent());
                                    // 原子性更新状态
                                    markAsNotified(meetingWarnTime);
                                } catch (Exception e) {
                                    log.error("提醒发送失败1，会议ID：{}", meetingWarnTime.getMeetingId(), e);
                                }
                            });
                        }
                    } catch (Exception e) {
                        log.error("提醒发送失败2，会议ID：{}", bProcess.getRefId(), e);
                    }
                });
            }
        }


    }

    private void markAsNotified(RMeetingWarnTime meetingWarnTime) {
        UpdateWrapper<RMeetingWarnTime> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("status", MeetingWarnStatusEnum.SENT)
                .eq("id", meetingWarnTime.getId())
                .eq("status", MeetingWarnStatusEnum.PROCESSING);

        int affectedRows = meetingWarnTimeMapper.update(null, updateWrapper);
        if (affectedRows == 0) {
            log.warn("状态更新SENT冲突，会议通知时间可能已被其他进程处理，会议提醒时间表ID：{}", meetingWarnTime.getId());
        }
    }*/



}
