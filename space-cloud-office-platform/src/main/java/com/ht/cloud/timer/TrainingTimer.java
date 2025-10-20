package com.ht.cloud.timer;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.enums.TrainingStatusEnum;
import com.ht.cloud.enums.UserCourseStatusEnum;
import com.ht.cloud.model.entity.BTraining;
import com.ht.cloud.model.entity.RUserTraining;
import com.ht.cloud.service.IBTrainingService;
import com.ht.cloud.service.IRUserTrainingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
public class TrainingTimer {

    @Autowired
    private IBTrainingService trainingService;

    @Autowired
    private IRUserTrainingService userTrainingService;

    /**
     * 每天早上9点通知未参加培训的用户
     */
    @Scheduled(cron = "0 30 9 * * ?")
    public void notifyUnTrainingUser() {
        trainingService.lambdaQuery().eq(BTraining::getStatus  ,TrainingStatusEnum.PUBLISHED).list()
            .forEach(training -> {

                List<Long> notifyUserIds = userTrainingService.lambdaQuery()
                        .eq(RUserTraining::getTrainingId,training.getId())
                        .eq(RUserTraining::getStatus,UserCourseStatusEnum.ING)
                        .list().stream().map(RUserTraining::getUserId).collect(Collectors.toList());
                log.info("查询 【{} 】下未完成培训的用户,未完成数量{} ",training.getTitle(),notifyUserIds.size());
                if(CollectionUtil.isEmpty(notifyUserIds)){
                    //统一发送卡片通知
                    String content = String.format("您的培训任务《%s》，培训时间 %s~%s，请及时参加~", training.getTitle()
                            , LocalDateTimeUtil.formatNormal(training.getTrainStartTime()) ,LocalDateTimeUtil.formatNormal(training.getTrainEndTime()));
                    trainingService.sendDingCard(content,training,List.of(1555462090354814970L));
                }
            });
    }

}