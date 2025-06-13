package com.ht.cloud.timer;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ht.cloud.enums.ExamTaskNotifyChannelEnum;
import com.ht.cloud.enums.ExamTaskNotifyStatusEnum;
import com.ht.cloud.enums.ExamTaskNotifyTypeEnum;
import com.ht.cloud.model.dto.ding.DingRobotConfigDTO;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.entity.BExamTaskNotify;
import com.ht.cloud.model.entity.RExamTaskJoinUser;
import com.ht.cloud.service.IBExamTaskService;
import com.ht.cloud.service.impl.BExamTaskNotifyServiceImpl;
import com.ht.cloud.service.IRExamTaskJoinUserService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ExamTimer {

    @Autowired
    private BExamTaskNotifyServiceImpl examTaskNotifyService;

    @Autowired
    private IRExamTaskJoinUserService examTaskJoinUserService;

    @Autowired
    private IBExamTaskService examTaskService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    // 假设钉钉机器人配置从配置中心或数据库获取，这里用占位
    private DingRobotConfigDTO getDingRobotConfig() {
        DingRobotConfigDTO config = new DingRobotConfigDTO();
        config.setWebhook("你的钉钉机器人webhook");
        config.setSignKey("你的钉钉机器人signKey");
        return config;
    }

    /**
     * 每分钟检查并推送考试任务通知，严格幂等
     */
//    @Scheduled(cron = "0 * * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void checkAndSendExamTaskNotify() {
        // 只查未通知且到点的
        LambdaQueryWrapper<BExamTaskNotify> query = new LambdaQueryWrapper<BExamTaskNotify>()
                .eq(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.NOT_NOTIFY)
                .le(BExamTaskNotify::getNotifyTime, LocalDateTime.now())
                .eq(BExamTaskNotify::getNotifyType, ExamTaskNotifyTypeEnum.BEFORE_START)
                .eq(BExamTaskNotify::getNotifyChannel, ExamTaskNotifyChannelEnum.DING_DING);
        List<BExamTaskNotify> notifyList = examTaskNotifyService.list(query);
        if (CollectionUtil.isEmpty(notifyList)) {
            return;
        }
        for (BExamTaskNotify notify : notifyList) {
            // 幂等控制：先原子性更新为处理中，防止并发重复推送
            LambdaUpdateWrapper<BExamTaskNotify> updateWrapper = new LambdaUpdateWrapper<BExamTaskNotify>()
                    .eq(BExamTaskNotify::getId, notify.getId())
                    .eq(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.NOT_NOTIFY)
                    .set(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.PROCESSING) // 先占位为处理中
                    .set(BExamTaskNotify::getUpdateTime, LocalDateTime.now());
            boolean locked = examTaskNotifyService.update(updateWrapper);
            if (!locked) {
                // 已被其他任务处理
                continue;
            }
            try {
                // 获取所有需要通知的用户
                /*LambdaQueryWrapper<RExamTaskJoinUser> userQuery = new LambdaQueryWrapper<RExamTaskJoinUser>()
                        .eq(RExamTaskJoinUser::getExamTaskId, notify.getExamTaskId());
                List<RExamTaskJoinUser> joinUsers = examTaskJoinUserService.list(userQuery);*/
                BExamTask examTask = examTaskService.lambdaQuery().eq(BExamTask::getId, notify.getExamTaskId()).one();
                String joinUserIds = examTask.getJoinUserIds();
                List<Long> userIdList = JacksonUtil.jsonToList(joinUserIds, Long.class);
                if (CollectionUtil.isEmpty(userIdList)) {
                    log.warn("考试任务[{}]无通知用户", notify.getExamTaskId());
                    continue;
                }
                // 获取用户钉钉id
                CommonResponse<Map<Long, UserBasicInfoVo>> userMapResp = spaceFusionBasicFeignService.userBasicMap();
                Map<Long, UserBasicInfoVo> userMap = userMapResp.getInfo();
                List<String> dingIdList = userIdList.stream()
                        .map(userMap::get)
                        .filter(u -> u != null && u.getDingId() != null)
                        .map(UserBasicInfoVo::getDingId)
                        .collect(Collectors.toList());
                if (CollectionUtil.isEmpty(dingIdList)) {
                    log.warn("考试任务[{}]无有效钉钉用户", notify.getExamTaskId());
                    continue;
                }
                // 构造钉钉消息内容
                String title = "考试提醒";
                String content = "您有一场考试即将开始，请及时参加。";
                // 调用ServiceImpl的卡片推送方法
                boolean success = examTaskNotifyService.sendExamNotifyCard(title, content, dingIdList);
                // 更新状态
                LambdaUpdateWrapper<BExamTaskNotify> finishWrapper = new LambdaUpdateWrapper<BExamTaskNotify>()
                        .eq(BExamTaskNotify::getId, notify.getId())
                        .set(BExamTaskNotify::getStatus, success ? ExamTaskNotifyStatusEnum.NOTIFIED : ExamTaskNotifyStatusEnum.NOTIFY_FAILED)
                        .set(BExamTaskNotify::getUpdateTime, LocalDateTime.now())
                        .set(BExamTaskNotify::getRetryCount, (notify.getRetryCount() == null ? 1 : notify.getRetryCount() + 1));
                examTaskNotifyService.update(finishWrapper);
                log.info("考试任务[{}]通知发送{}", notify.getExamTaskId(), success ? "成功" : "失败");
            } catch (Exception e) {
                log.error("考试任务[{}]通知发送异常", notify.getExamTaskId(), e);
            }
        }
    }
} 