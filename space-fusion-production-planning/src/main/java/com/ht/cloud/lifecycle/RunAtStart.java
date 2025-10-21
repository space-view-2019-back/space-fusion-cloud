package com.ht.cloud.lifecycle;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.service.IBAssessmentPlansService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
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
import java.util.List;
import java.util.Map;


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IBAssessmentPlansService assessmentPlansService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public void run(ApplicationArguments args) throws ApiException {
//        fixApplyData();
    }

//    private void fixData() {
//        Map<String, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.getUserNameMapping(OfficeStatusEnum.WORK).getInfo();
//        assessmentPlansService.lambdaQuery()
//                .isNotNull(BAssessmentPlans::getResponsiblePersonIdTemp)
//                .isNull(BAssessmentPlans::getResponsiblePersonId)
//                .list().forEach(item->{
//                    UserBasicInfoVo userBasicInfoVo =   userBasicInfoVoMap.get (item.getResponsiblePersonIdTemp());
//                    if(ObjectUtil.isNotNull(userBasicInfoVo)){
//                        assessmentPlansService.lambdaUpdate()
//                                .set(BAssessmentPlans::getResponsiblePersonId,userBasicInfoVo.getId())
//                                .set(BAssessmentPlans::getResponsibleDepartmentId,userBasicInfoVo.getDeptId())
//                                .eq(BAssessmentPlans::getId,item.getId()).update();
//                    }
//                });
//    }
//
//    private void fixApplyData() {
//        log.info("======fixApplyData==START===");
//        Map<String, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.getUserNameMapping(OfficeStatusEnum.WORK).getInfo();
//        assessmentPlansService.lambdaQuery()
//                .isNotNull(BAssessmentPlans::getResponsiblePersonIdTemp)
//                .list().forEach(item->{
//                    UserBasicInfoVo userBasicInfoVo =   userBasicInfoVoMap.get (item.getResponsiblePersonIdTemp());
//                    if(ObjectUtil.isNotNull(userBasicInfoVo)){
//                        assessmentPlansService.lambdaUpdate()
//                                .set(BAssessmentPlans::getCompletionApproveId,userBasicInfoVo.getId())
//                                .eq(BAssessmentPlans::getId,item.getId()).update();
//                        log.info("更新【{}】审批人为：{}",item.getPlanContent(),item.getResponsiblePersonIdTemp());
//                    }
//                });
//        log.info("======fixApplyData==END===");
//    }

    /**
     * 定時執行，判斷計劃是否逾期，並更新執行時間和狀態
     */
    @Scheduled(cron = "0/13 * * * * ?")
    public void autoUpdateStatus() {
        //任务类型 - 提前XX天通知
        LocalDate now = LocalDate.now();
        //状态更新  未启动====》》》》进行中
        assessmentPlansService.lambdaUpdate()
                .in(BAssessmentPlans::getStatus, List.of(PlanStatusEnum.NOT_STARTED,PlanStatusEnum.OVERDUE))
                .le(BAssessmentPlans::getStartDate, now)
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .eq(BAssessmentPlans::getDelFlag, DeleteFlagEnum.NORMAL)
                .eq(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                .set(BAssessmentPlans::getStatus, PlanStatusEnum.IN_PROGRESS).update();
        //状态更新  进行中====》》》》已逾期
        assessmentPlansService.setOverdueData(now);
    }

    @Scheduled(cron = "0 30 08 * * ?")
    public void autoSendNotify() {
        //任务类型 - 提前XX天通知
        LocalDate now = LocalDate.now();
        Map<PlanTypeEnum,Integer> planTypeEnumMap = JacksonUtil.jsonToMap(customDictService.getValue("CARD_NOTIFY_CONFIG"),PlanTypeEnum.class,Integer.class);
        //道道逾期阈值，需要通知责任人
        planTypeEnumMap.forEach((key,val)->{
            if(!PlanTypeEnum.CONTRACT.equals(key)){
                assessmentPlansService.notifyDelayUser(key,now.plusDays(val),Boolean.FALSE);
            }
        });
        //已经逾期了，需要通知责任人
        assessmentPlansService.notifyDelayUser(null, now,Boolean.TRUE);
    }


}
