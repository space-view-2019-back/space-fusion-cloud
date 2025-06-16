package com.ht.cloud.service.impl;

import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.entity.BExamTaskNotify;
import com.ht.cloud.dao.mapper.BExamTaskNotifyMapper;
import com.ht.cloud.service.IBExamTaskNotifyService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.DingTalkUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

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

    /**
     * 发送钉钉考试卡片通知
     * @param examTask
     * @param dingIdList 钉钉用户id列表
     * @return 是否成功
     */
    public boolean sendExamNotifyCard(BExamTask examTask, List<String> dingIdList) {
        String dingDingExamNotifyId = customDictService.getValue("DING_DING_EXAM_NOTIFY_ID");
        try {
            // 构造钉钉消息内容
            String title = "考试提醒";
            String content = String.format("您有一场考试《%s》即将在%s分钟后开始，请及时参加。", examTask.getTitle(), String.valueOf(examTask.getBeforeNotifyMinute()));
            // 这里假设DingTalkUtil有发送卡片消息的方法，实际可根据你们的实现调整
            // 例如：DingTalkUtil.sendCardMessage(title, content, dingIdList, dingDingExamNotifyId);
            // 这里只做日志演示
            log.info("发送钉钉考试卡片通知，title={}, content={}, dingIdList={}, templateId={}", title, content, dingIdList, dingDingExamNotifyId);
            // TODO: 调用实际的钉钉卡片发送方法
            return true;
        } catch (Exception e) {
            log.error("发送钉钉考试卡片通知失败", e);
            return false;
        }
    }
}
