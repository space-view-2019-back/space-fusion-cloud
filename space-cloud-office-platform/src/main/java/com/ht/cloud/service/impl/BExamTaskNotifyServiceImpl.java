package com.ht.cloud.service.impl;

import cn.hutool.core.net.URLEncodeUtil;
import com.ht.cloud.enums.ExamTaskNotifyTypeEnum;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.entity.BExamTaskNotify;
import com.ht.cloud.dao.mapper.BExamTaskNotifyMapper;
import com.ht.cloud.service.IBExamTaskNotifyService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.DingDingUtil;
import com.ht.cloud.utils.DingTalkUtil;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-12
 */
@Service
@Slf4j
public class BExamTaskNotifyServiceImpl extends ServiceImpl<BExamTaskNotifyMapper, BExamTaskNotify> implements IBExamTaskNotifyService {

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private DingDingUtil dingDingUtil;

    @Autowired
    private IRocketMQService rocketMQService;

    /**
     * 发送钉钉考试卡片通知
     * @param examTask
     * @param userIdList 用户id列表
     * @return 是否成功
     */
    public boolean sendExamNotifyCard(BExamTask examTask, BExamRecord examRecord, List<Long> userIdList, ExamTaskNotifyTypeEnum notifyType) {
        String dingDingExamNotifyId = customDictService.getValue("DING_DING_EXAM_NOTIFY_ID");
        try {
            // 构造钉钉消息内容
            String content = null;
            if(ExamTaskNotifyTypeEnum.BEFORE_START.equals(notifyType)) {
                content = String.format("您有一场考试《%s》即将在%s分钟后开始，请及时参加。", examTask.getTitle(), String.valueOf(examTask.getBeforeNotifyMinute()));
            } else if (ExamTaskNotifyTypeEnum.BEFORE_END.equals(notifyType)){
                content = String.format("您有一场考试《%s》即将在5分钟后结束，请及时提交。", examTask.getTitle());
            } else if(ExamTaskNotifyTypeEnum.MANUAL_REMIND.equals(notifyType)) {
                content = String.format("您有一场考试《%s》，请及时参加。", examTask.getTitle());
            }
            // 这里假设DingTalkUtil有发送卡片消息的方法，实际可根据你们的实现调整
            // 例如：DingTalkUtil.sendCardMessage(title, content, dingIdList, dingDingExamNotifyId);
            log.info("发送钉钉考试卡片通知 content={}, userIdList={}, templateId={}", content, userIdList, dingDingExamNotifyId);

            DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.EXAM, content, userIdList,examTask.getId(), DingCardRedirectEnum.EXAM);
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);

            return true;
        } catch (Exception e) {
            log.error("发送钉钉考试卡片通知失败", e);
            return false;
        }
    }

    /**
     * 发送钉钉考试卡片通知，未考试或者不及格
     * @param examTask
     * @param userIdList 用户id列表
     * @return 是否成功
     */
    public boolean sendNotExamSuccessNotifyCard(BExamTask examTask, List<Long> userIdList, String content) {
        String dingDingExamNotifyId = customDictService.getValue("DING_DING_EXAM_NOTIFY_ID");
        try {

            // 这里假设DingTalkUtil有发送卡片消息的方法，实际可根据你们的实现调整
            // 例如：DingTalkUtil.sendCardMessage(title, content, dingIdList, dingDingExamNotifyId);
            log.info("发送钉钉考试卡片通知，content={}, userIdList={}, templateId={}", content, userIdList, dingDingExamNotifyId);

            DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.EXAM, content, userIdList,examTask.getId(), DingCardRedirectEnum.EXAM);
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);

            return true;
        } catch (Exception e) {
            log.error("发送钉钉考试卡片通知失败", e);
            return false;
        }
    }
}
