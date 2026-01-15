package com.sf.basic.timer;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sf.basic.model.entity.SUserCertificate;
import com.sf.basic.model.enums.NotifyStatusEnum;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.IDSysDictService;
import com.sf.basic.service.ISUserCertificateService;
import com.sf.basic.service.ISUserService;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
@Slf4j
@Profile(SfCoreSystemGlobalConstant.UN_SAT_KEY)
public class CertificateTimer {

    @Autowired
    private ISUserCertificateService userCertificateService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private IDSysDictService dictService;

    /**
     * 复审通知定时任务
     * 上午十点通知
     */
    @Transactional(rollbackFor = Exception.class)
    @Scheduled(cron = "0 0 10 * * ?")
    public void certificateReviewNotice() {
        log.info("复审通知定时任务开始执行");
        // 当前日期加一个月
        LocalDate thisDayNextMonth = LocalDate.now().plusMonths(1);
        List<SUserCertificate> list = userCertificateService.lambdaQuery()
                .eq(SUserCertificate::getExpireDate, thisDayNextMonth)
                .eq(SUserCertificate::getDeleteFlag, Boolean.FALSE)
                .eq(SUserCertificate::getWhetherNeedReview, Boolean.TRUE)
                .eq(SUserCertificate::getNotifyStatus, NotifyStatusEnum.NOT_NOTIFY)
                .list();
        if(CollectionUtil.isEmpty(list)){
            return;
        }

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userService.basicInfoMap(new ArrayList<>());

        for(SUserCertificate userCertificate : list){
            // 幂等控制：先原子性更新为处理中，防止并发重复推送
            LambdaUpdateWrapper<SUserCertificate> updateWrapper = new LambdaUpdateWrapper<SUserCertificate>()
                    .eq(SUserCertificate::getId, userCertificate.getId())
                    .eq(SUserCertificate::getNotifyStatus, NotifyStatusEnum.NOT_NOTIFY)
                    .set(SUserCertificate::getNotifyStatus, NotifyStatusEnum.PROCESSING); // 先占位为处理中
            boolean locked = userCertificateService.update(updateWrapper);
            if (!locked) {
                // 已被其他任务处理
                continue;
            }
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(userCertificate.getUserId());
            if(Objects.isNull(userBasicInfoVo)){
                updateTaskNotify(userCertificate, false, "证书复审通知发送失败，此人可能已离职");
                continue;
            }
            String title = String.format("%s，证书需要复审，证书：%s", userBasicInfoVo.getNickname(), userCertificate.getCertificateName());
            List<Long> receiverUserIds = new ArrayList<>();
            receiverUserIds.add(userBasicInfoVo.getId());
            if(Objects.nonNull(userBasicInfoVo.getParentId())){
                receiverUserIds.add(userBasicInfoVo.getParentId());
            }
            String contractCertificateNotifyHrDepts = dictService.getValue("CONTRACT_CERTIFICATE_NOTIFY_HR_DEPT_LIST");
            List<Long> contractCertificateNotifyHrDeptList = JacksonUtil.jsonToList(contractCertificateNotifyHrDepts, Long.class);
            List<Long> contractCertificateNotifyHrUserIdList = null;
            if(CollectionUtil.isNotEmpty(contractCertificateNotifyHrDeptList)){
                Map<Long, List<UserBasicInfoVo>> deptIdEmployeesInfo = deptService.getDeptIdEmployeesInfo(contractCertificateNotifyHrDeptList);
                // 转换成List<UserBasicInfoVo>
                List<UserBasicInfoVo> contractCertificateNotifyHrListVoList = deptIdEmployeesInfo.values().stream().flatMap(List::stream).toList();
                // contractCertificateNotifyHrListVoList转换成id List
                contractCertificateNotifyHrUserIdList = contractCertificateNotifyHrListVoList.stream().map(UserBasicInfoVo::getId).distinct().toList();
            }

            if(CollectionUtil.isNotEmpty(contractCertificateNotifyHrUserIdList)){
                receiverUserIds.addAll(contractCertificateNotifyHrUserIdList);
            }
            // 去重
            receiverUserIds = receiverUserIds.stream().distinct().toList();
            try {
                DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.CERTIFICATE_REVIEW, title, receiverUserIds,0L, DingCardRedirectEnum.CERTIFICATE_REVIEW);
                rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
                boolean success = true;
                String remark = String.format("证书复审[%s]通知发送%s", userCertificate.getId(), success ? "成功" : "失败");
                updateTaskNotify(userCertificate, success, remark);
            } catch (Exception e) {
                updateTaskNotify(userCertificate, false, "证书复审通知发送异常");
                log.error("证书[{}]复审通知发送异常", userCertificate.getId(), e);
            }
        }
    }

    private void updateTaskNotify(SUserCertificate notify, boolean success, String remark) {
        LambdaUpdateWrapper<SUserCertificate> finishWrapper = new LambdaUpdateWrapper<SUserCertificate>()
                .eq(SUserCertificate::getId, notify.getId())
                .eq(SUserCertificate::getNotifyStatus, NotifyStatusEnum.PROCESSING)
                .set(SUserCertificate::getNotifyStatus, success ? NotifyStatusEnum.NOTIFIED : NotifyStatusEnum.NOTIFY_FAILED)
                .set(SUserCertificate::getSystemRemark, remark);
        userCertificateService.update(finishWrapper);
    }
}
