package com.ht.cloud.service.impl;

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
     * @param title 标题
     * @param content 内容
     * @param dingIdList 钉钉用户id列表
     * @return 是否成功
     */
    public boolean sendExamNotifyCard(String title, String content, List<String> dingIdList) {
        String dingDingExamNotifyId = customDictService.getValue("DingDingExamNotifyId");
        try {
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
