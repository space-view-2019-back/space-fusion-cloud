package com.sf.basic.timer;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.mq.service.IRocketMQService;
import com.sf.basic.model.entity.SUserCertificate;
import com.sf.basic.model.entity.SUserContract;
import com.sf.basic.model.enums.NotifyStatusEnum;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.IDSysDictService;
import com.sf.basic.service.ISUserCertificateService;
import com.sf.basic.service.ISUserContractService;
import com.sf.basic.service.ISUserService;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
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
public class ContractTimer {
    @Autowired
    private ISUserContractService userContractService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBDeptService deptService;

    @Autowired
    private IDSysDictService dictService;

    /**
     * 合同到期定时任务
     * 上午十点通知
     */
    @Transactional(rollbackFor = Exception.class)
    @Scheduled(cron = "0 0 10 * * ?")
    public void contractEndNotice() {
        log.info("合同到期定时任务开始执行");
        // 当前日期加一个月
        LocalDate thisDayNextMonth = LocalDate.now().plusMonths(1);
        List<SUserContract> list = userContractService.lambdaQuery()
                .eq(SUserContract::getEndDate, thisDayNextMonth)
                .eq(SUserContract::getDeleteFlag, Boolean.FALSE)
                .isNull(SUserContract::getTerminationDate)
                .eq(SUserContract::getWhetherOpenEnded, Boolean.FALSE)
                .eq(SUserContract::getNotifyStatus, NotifyStatusEnum.NOT_NOTIFY)
                .list();
        if(CollectionUtil.isEmpty(list)){
            return;
        }

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userService.basicInfoMap(new ArrayList<>());

        for(SUserContract userContract : list){
            // 幂等控制：先原子性更新为处理中，防止并发重复推送
            LambdaUpdateWrapper<SUserContract> updateWrapper = new LambdaUpdateWrapper<SUserContract>()
                    .eq(SUserContract::getId, userContract.getId())
                    .eq(SUserContract::getNotifyStatus, NotifyStatusEnum.NOT_NOTIFY)
                    .set(SUserContract::getNotifyStatus, NotifyStatusEnum.PROCESSING); // 先占位为处理中
            boolean locked = userContractService.update(updateWrapper);
            if (!locked) {
                // 已被其他任务处理
                continue;
            }

            List<SUserContract> userContractListCurrentUser = userContractService.lambdaQuery().eq(SUserContract::getUserId, userContract.getUserId()).eq(SUserContract::getDeleteFlag, Boolean.FALSE).list();
            // 查询是否存在开始时间大于当前日期的contract
            boolean anyMatchNewContract = userContractListCurrentUser.stream().anyMatch(userContractIn -> userContractIn.getStartDate().isAfter(LocalDate.now()));
            if(anyMatchNewContract){
                updateTaskNotify(userContract, false, "劳动合同到期通知发送失败， 当前用户已经提前大于一个月续签了合同，contracts中存在开始时间大于当前日期的contract");
                continue;
            }
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(userContract.getUserId());
            if(Objects.isNull(userBasicInfoVo)){
                updateTaskNotify(userContract, false, "劳动合同到期通知发送失败，此人可能已离职");
                continue;
            }
            String title = String.format("%s的劳动合同一个月后到期", userBasicInfoVo.getNickname());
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
                DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.CONTRACT_EXPIRED, title, receiverUserIds,0L, DingCardRedirectEnum.CONTRACT_EXPIRED);
                rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
                boolean success = true;
                String remark = String.format("劳动合同到期[%s]通知发送%s", userContract.getId(), success ? "成功" : "失败");
                updateTaskNotify(userContract, success, remark);
            } catch (Exception e) {
                updateTaskNotify(userContract, false, "劳动合同到期通知发送异常");
                log.error("劳动合同到期[{}]通知发送异常", userContract.getId(), e);
            }
        }

    }

    private void updateTaskNotify(SUserContract notify, boolean success, String remark) {
        LambdaUpdateWrapper<SUserContract> finishWrapper = new LambdaUpdateWrapper<SUserContract>()
                .eq(SUserContract::getId, notify.getId())
                .eq(SUserContract::getNotifyStatus, NotifyStatusEnum.PROCESSING)
                .set(SUserContract::getNotifyStatus, success ? NotifyStatusEnum.NOTIFIED : NotifyStatusEnum.NOTIFY_FAILED)
                .set(SUserContract::getSystemRemark, remark);
        userContractService.update(finishWrapper);
    }
}
