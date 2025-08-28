package com.ht.cloud.lifecycle;

import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.service.IBAssessmentPlansService;
import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.utils.JacksonUtil;
import com.taobao.api.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IBAssessmentPlansService assessmentPlansService;

    @Autowired
    private IDCustomDictService customDictService;

    @Override
    public void run(ApplicationArguments args) throws ApiException {
    }

    /**
     * 定時執行，判斷計劃是否逾期，並更新執行時間和狀態
     */
    @Scheduled(cron = "0/13 * * * * ?")
    public void autoUpdateStatus() {
        //任务类型 - 提前XX天通知
        LocalDate now = LocalDate.now();
        //状态更新  未启动====》》》》进行中
        assessmentPlansService.lambdaUpdate()
                .eq(BAssessmentPlans::getStatus, PlanStatusEnum.NOT_STARTED)
                .lt(BAssessmentPlans::getStartDate, now)
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .set(BAssessmentPlans::getStatus, PlanStatusEnum.IN_PROGRESS).update();

        //状态更新  进行中====》》》》已逾期
        assessmentPlansService.lambdaUpdate()
                .eq(BAssessmentPlans::getStatus, PlanStatusEnum.IN_PROGRESS)
                .lt(BAssessmentPlans::getEndDate, now)
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .set(BAssessmentPlans::getStatus, PlanStatusEnum.OVERDUE).update();
    }

    @Scheduled(cron = "0 30 08 * * ?")
    public void autoSendNotify() {
        //任务类型 - 提前XX天通知
        LocalDate now = LocalDate.now();
        Map<PlanTypeEnum,Integer> planTypeEnumMap = JacksonUtil.jsonToMap(customDictService.getValue("CARD_NOTIFY_CONFIG"),PlanTypeEnum.class,Integer.class);
        //道道逾期阈值，需要通知责任人
        planTypeEnumMap.forEach((key,val)->{
            assessmentPlansService.notifyDelayUser(key,now.minusDays(val),Boolean.FALSE);
        });
        //已经逾期了，需要通知责任人
        assessmentPlansService.notifyDelayUser(null, now,Boolean.TRUE);
    }


}
