package com.ht.cloud.timer;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ht.cloud.enums.ExamRecordStatusEnum;
import com.ht.cloud.enums.ExamRecordTypeEnum;
import com.ht.cloud.enums.ExamTaskNotifyChannelEnum;
import com.ht.cloud.enums.ExamTaskNotifyStatusEnum;
import com.ht.cloud.enums.ExamTaskNotifyTypeEnum;
import com.ht.cloud.enums.ExamTaskStatusEnum;
import com.ht.cloud.model.dto.ding.DingRobotConfigDTO;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.entity.BExamTaskNotify;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.RExamTaskJoinUser;
import com.ht.cloud.service.IBExamTaskNotifyService;
import com.ht.cloud.service.IBExamTaskService;
import com.ht.cloud.service.IBExamRecordService;
import com.ht.cloud.service.impl.BExamTaskNotifyServiceImpl;
import com.ht.cloud.service.IRExamTaskJoinUserService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ExamTimer {

    @Autowired
    private IBExamTaskNotifyService examTaskNotifyService;

    @Autowired
    private IBExamTaskService examTaskService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBExamRecordService examRecordService;

    @Autowired
    private IRExamTaskJoinUserService examTaskJoinUserService;

    /**
     * 每分钟检查并推送考试任务通知，严格幂等
     */
    @Scheduled(cron = "0 * * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void checkAndSendExamTaskNotify() {
        // 只查未通知且到点的
        LambdaQueryWrapper<BExamTaskNotify> query = new LambdaQueryWrapper<BExamTaskNotify>()
                .eq(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.NOT_NOTIFY)
                .le(BExamTaskNotify::getNotifyTime, LocalDateTime.now())
                .in(BExamTaskNotify::getNotifyType, Arrays.asList(ExamTaskNotifyTypeEnum.BEFORE_START
                        , ExamTaskNotifyTypeEnum.BEFORE_END
                        , ExamTaskNotifyTypeEnum.BEFORE_EXAM_TASK_END))
                .eq(BExamTaskNotify::getNotifyChannel, ExamTaskNotifyChannelEnum.DING_DING);
        List<BExamTaskNotify> notifyList = examTaskNotifyService.list(query);
        if (CollectionUtil.isEmpty(notifyList)) {
            return;
        }

        // 获取用户钉钉id
        CommonResponse<Map<Long, UserBasicInfoVo>> userMapResp = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userMap = userMapResp.getInfo();

        for (BExamTaskNotify notify : notifyList) {
            // 幂等控制：先原子性更新为处理中，防止并发重复推送
            LambdaUpdateWrapper<BExamTaskNotify> updateWrapper = new LambdaUpdateWrapper<BExamTaskNotify>()
                    .eq(BExamTaskNotify::getId, notify.getId())
                    .eq(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.NOT_NOTIFY)
                    .set(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.PROCESSING); // 先占位为处理中
            boolean locked = examTaskNotifyService.update(updateWrapper);
            if (!locked) {
                // 已被其他任务处理
                continue;
            }
            try {
                ExamTaskNotifyTypeEnum notifyType = notify.getNotifyType();
                if(ExamTaskNotifyTypeEnum.BEFORE_START.equals(notifyType)){
                    // 获取所有需要通知的用户
                    BExamTask examTask = examTaskService.lambdaQuery().eq(BExamTask::getId, notify.getExamTaskId()).one();
                    String joinUserIds = examTask.getJoinUserIds();
                    List<Long> userIdList = JacksonUtil.jsonToList(joinUserIds, Long.class);
                    if (CollectionUtil.isEmpty(userIdList)) {
                        String remark = String.format("[%s]_考试任务[%s]无通知用户", notifyType, notify.getExamTaskId());
                        log.warn(remark);
                        updateTaskNotify(notify, false, remark);
                        continue;
                    }

                    List<String> dingIdList = userIdList.stream()
                            .map(userMap::get)
                            .filter(u -> u != null && u.getDingId() != null)
                            .map(UserBasicInfoVo::getDingId)
                            .collect(Collectors.toList());
                    if (CollectionUtil.isEmpty(dingIdList)) {
                        String remark = String.format("[%s]_考试任务[%s]无有效钉钉用户", notifyType, notify.getExamTaskId());
                        log.warn(remark);
                        updateTaskNotify(notify, false, remark);
                        continue;
                    }
                    // 调用ServiceImpl的卡片推送方法
                    boolean success = examTaskNotifyService.sendExamNotifyCard(examTask, null, dingIdList, notify.getSystemId(), notifyType);
                    // 更新状态
                    String remark = String.format("[%s]_考试任务[%s]通知发送%s", notifyType, notify.getExamTaskId(), success ? "成功" : "失败");
                    updateTaskNotify(notify, success, remark);
                    log.info(remark);
                } else if (ExamTaskNotifyTypeEnum.BEFORE_END.equals(notifyType)){
                    BExamTask examTask = examTaskService.lambdaQuery().eq(BExamTask::getId, notify.getExamTaskId()).one();
                    BExamRecord examRecord = examRecordService.lambdaQuery().eq(BExamRecord::getId, notify.getRecordId()).one();
                    if(examRecord == null){
                        String remark = String.format("[%s]_考试任务[%s]无考试记录", notify.getExamTaskId());
                        updateTaskNotify(notify, false, remark);
                        continue;
                    }
                    UserBasicInfoVo userBasicInfoVo = userMap.get(examRecord.getUserId());
                    if(userBasicInfoVo == null){
                        String remark = String.format("[%s]_考试记录[%s]无通知用户", notifyType, notify.getRecordId());
                        updateTaskNotify(notify, false, remark);
                        continue;
                    }
                    String dingId = userBasicInfoVo.getDingId();
                    boolean success = examTaskNotifyService.sendExamNotifyCard(examTask, examRecord, Arrays.asList(dingId), notify.getSystemId(), notifyType);
                    // 更新状态
                    String remark = String.format("[%s]_考试任务[%s]通知发送%s", notifyType, notify.getExamTaskId(), success ? "成功" : "失败");
                    updateTaskNotify(notify, success, remark);
                    log.info(remark);
                } else if (ExamTaskNotifyTypeEnum.BEFORE_EXAM_TASK_END.equals(notifyType)){
                    VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                        Long appointExamTaskId = notify.getExamTaskId();
                        checkAndSendExamTaskNoExamOrRepeatUserNotifyMain(appointExamTaskId);
                    });
                    // 更新状态
                    String remark = String.format("[%s]_考试任务[%s]通知发送%s", notifyType, notify.getExamTaskId(), true ? "成功" : "失败");
                    updateTaskNotify(notify, true, remark);
                    log.info(remark);
                } else {
                    // 更新状态
                    String remark = String.format("考试任务[%s]通知发送%s", notify.getExamTaskId(), false ? "成功" : "失败");
                    updateTaskNotify(notify, false, remark);
                    log.info(remark);
                }
            } catch (Exception e) {
                updateTaskNotify(notify, false, "考试任务通知发送异常");
                log.error("考试任务[{}]通知发送异常", notify.getExamTaskId(), e);
            }
        }
    }

    private void updateTaskNotify(BExamTaskNotify notify, boolean success, String remark) {
        LambdaUpdateWrapper<BExamTaskNotify> finishWrapper = new LambdaUpdateWrapper<BExamTaskNotify>()
                .eq(BExamTaskNotify::getId, notify.getId())
                .eq(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.PROCESSING)
                .set(BExamTaskNotify::getStatus, success ? ExamTaskNotifyStatusEnum.NOTIFIED : ExamTaskNotifyStatusEnum.NOTIFY_FAILED)
                .set(BExamTaskNotify::getUpdateTime, LocalDateTime.now())
                .set(BExamTaskNotify::getRetryCount, (notify.getRetryCount() == null ? 1 : notify.getRetryCount() + 1))
                .set(BExamTaskNotify::getSystemRemark, remark);
        examTaskNotifyService.update(finishWrapper);
    }

    /**
     * 每分钟检查并自动提交超时未交卷的考试记录
     */
    @Scheduled(cron = "0 * * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void checkAndAutoSubmitTimeoutExamRecord() {
        LambdaQueryWrapper<BExamRecord> query = new LambdaQueryWrapper<BExamRecord>()
                .eq(BExamRecord::getStatus, ExamRecordStatusEnum.ING)
                .lt(BExamRecord::getMaxSubmitTime, LocalDateTime.now());
        List<BExamRecord> timeoutList = examRecordService.list(query);
        if (CollectionUtil.isEmpty(timeoutList)) {
            return;
        }
        for (BExamRecord record : timeoutList) {
            try {
                record.setSystemRemark("考试任务已超时，系统自动提交");
                CommonResponse<?> commonResponse = examRecordService.calcAndUpdateExamScore(record);
                if (!commonResponse.isStatus()) {
                    log.error("超时考试记录[{}]自动提交失败", record.getId());
                }
                log.info("超时考试记录[{}]已自动提交", record.getId());
            } catch (Exception e) {
                log.error("超时考试记录[{}]自动提交失败", record.getId(), e);
            }
        }
    }

    /**
     * 每天早上9点通知未参加考试，或者参加考试不及格的用户
     */
    @Scheduled(cron = "0 0 9 * * ?")
    public void checkAndSendExamTaskNoExamOrRepeatUserNotify() {
        // 不判断节假日
        checkAndSendExamTaskNoExamOrRepeatUserNotifyMain(null);
    }

    private void checkAndSendExamTaskNoExamOrRepeatUserNotifyMain(Long appointExamTaskId) {
        // 查询所有正在进行的考试任务
        LambdaQueryWrapper<BExamTask> examTaskQuery = new LambdaQueryWrapper<BExamTask>()
                .eq(BExamTask::getStatus, ExamTaskStatusEnum.PUBLISHED)
                .gt(BExamTask::getEndTime, LocalDateTime.now())
                .eq(BExamTask::getDeleteFlag, false);

        // 如果appointExamTaskId不为null，则加上id等于appointExamTaskId的条件
        if (appointExamTaskId != null) {
            examTaskQuery.eq(BExamTask::getId, appointExamTaskId);
        }

        List<BExamTask> examTaskList = examTaskService.list(examTaskQuery);
        if(CollectionUtil.isEmpty(examTaskList)){
            return;
        }
        // 获取用户钉钉id
        CommonResponse<Map<Long, UserBasicInfoVo>> userMapResp = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userMap = userMapResp.getInfo();

        List<Long> examTaskIdList = examTaskList.stream().map(BExamTask::getId).toList();
        // taskId Map
        Map<Long, BExamTask> examTaskMap = examTaskList.stream().collect(Collectors.toMap(BExamTask::getId, v -> v));
        // 查出关联的人
        List<RExamTaskJoinUser> examTaskJoinUserList = examTaskJoinUserService.lambdaQuery()
                .in(RExamTaskJoinUser::getExamTaskId, examTaskIdList)
                .list();

        // 查询所有考试记录
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().in(BExamRecord::getExamTaskId, examTaskIdList).list();
        // 按照taskId分组，获取每个任务下的应参加用户
        Map<Long, List<RExamTaskJoinUser>> taskJoinUserMap = examTaskJoinUserList.stream()
                .collect(Collectors.groupingBy(RExamTaskJoinUser::getExamTaskId));
        // 按照taskId和userId分组，获取每个任务下每个用户的考试记录
        Map<Long, Map<Long, List<BExamRecord>>> examRecordMap = examRecordList.stream()
                .collect(Collectors.groupingBy(BExamRecord::getExamTaskId, Collectors.groupingBy(BExamRecord::getUserId)));

        // 用于收集未参加考试和未及格的用户及其任务
        // key: examTaskId, value: List<userId>
        Map<Long, List<Long>> notJoinUserMap = new java.util.HashMap<>();
        Map<Long, List<Long>> notPassUserMap = new java.util.HashMap<>();

        for (BExamTask examTask : examTaskList) {
            Long taskId = examTask.getId();
            List<RExamTaskJoinUser> joinUsers = taskJoinUserMap.getOrDefault(taskId, List.of());
            Map<Long, List<BExamRecord>> userExamRecords = examRecordMap.getOrDefault(taskId, Map.of());

            for (RExamTaskJoinUser joinUser : joinUsers) {
                Long userId = joinUser.getUserId();
                List<BExamRecord> records = userExamRecords.get(userId);
                if (records == null || records.isEmpty()) {
                    // 未参加考试
                    notJoinUserMap.computeIfAbsent(taskId, k -> CollectionUtil.newArrayList()).add(userId);
                    log.info("用户[{}]未参加考试任务[{}]", userId, taskId);
                } else {
                    Boolean needRepeatExam = examTask.getNeedRepeatExam();
                    if(needRepeatExam){
                        Long maxRepeatExamCount = examTask.getMaxRepeatExamCount();
                        List<BExamRecord> repectExamRecordList = records.stream().filter(bExamRecord -> ExamRecordTypeEnum.REPEAT_EXAM.equals(bExamRecord.getType())).collect(Collectors.toList());
                        if(repectExamRecordList.size() < maxRepeatExamCount){
                            // 判断是否有及格记录（只要有一条whetherPass==true就算及格）
                            boolean hasPass = records.stream().anyMatch(r -> Boolean.TRUE.equals(r.getWhetherPass()));
                            if (!hasPass) {
                                notPassUserMap.computeIfAbsent(taskId, k -> CollectionUtil.newArrayList()).add(userId);
                                log.info("用户[{}]参加了考试任务[{}]但未及格", userId, taskId);
                            }
                        }
                    }
                }
            }
        }

        CommonResponse<SystemApiVo> systemApiVoCommonResponse = spaceFusionBasicFeignService.platformAppConfig("oa");
        if(!systemApiVoCommonResponse.isStatus()){
            log.error("获取系统配置失败systemApiVoCommonResponse");
            return;
        }
        SystemApiVo systemApiVo = systemApiVoCommonResponse.getInfo();

        if(CollectionUtil.isNotEmpty(notJoinUserMap)){
            // 输出结果示例（可根据实际需求进行后续通知等处理）
            notJoinUserMap.forEach((taskId, userIds) -> {
                if (CollectionUtil.isEmpty(userIds)) {
                    String remark = String.format("notJoinUserMap未参加考试通知，考试任务[%s]无通知用户", taskId);
                    log.warn(remark);
                    return;
                }
                List<String> dingIdList = userIds.stream()
                        .map(userMap::get)
                        .filter(u -> u != null && u.getDingId() != null)
                        .map(UserBasicInfoVo::getDingId)
                        .collect(Collectors.toList());
                if (CollectionUtil.isEmpty(dingIdList)) {
                    String remark = String.format("notJoinUserMap未参加考试通知，考试任务[%s]无有效钉钉用户", taskId);
                    log.warn(remark);
                   return;
                }
                log.info("notJoinUserMap考试任务[{}]未参加考试的用户: {}", taskId, userIds);
                BExamTask bExamTask = examTaskMap.get(taskId);
                String content = String.format("您有一场考试《%s》未参加，请及时参加。", bExamTask.getTitle());
                examTaskNotifyService.sendNotExamSuccessNotifyCard(bExamTask, dingIdList, systemApiVo.getId(), content);
            });
        }
        if(CollectionUtil.isNotEmpty(notPassUserMap)) {
            notPassUserMap.forEach((taskId, userIds) -> {
                if (CollectionUtil.isEmpty(userIds)) {
                    String remark = String.format("notPassUserMap未参加考试通知，考试任务[%s]无通知用户", taskId);
                    log.warn(remark);
                    return;
                }
                List<String> dingIdList = userIds.stream()
                        .map(userMap::get)
                        .filter(u -> u != null && u.getDingId() != null)
                        .map(UserBasicInfoVo::getDingId)
                        .collect(Collectors.toList());
                if (CollectionUtil.isEmpty(dingIdList)) {
                    String remark = String.format("notPassUserMap未参加考试通知，考试任务[%s]无有效钉钉用户", taskId);
                    log.warn(remark);
                    return;
                }
                log.info("notPassUserMap考试任务[{}]未参加考试的用户: {}", taskId, userIds);
                BExamTask bExamTask = examTaskMap.get(taskId);
                String content = String.format("您有一场考试《%s》未及格，请及时考试。", bExamTask.getTitle());
                examTaskNotifyService.sendNotExamSuccessNotifyCard(bExamTask, dingIdList, systemApiVo.getId(), content);
            });
        }
    }
}