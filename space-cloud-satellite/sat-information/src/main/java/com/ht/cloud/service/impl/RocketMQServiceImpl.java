package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.core.incrementer.DefaultIdentifierGenerator;
import com.ht.cloud.service.RocketMQService;
import com.sf.core.utils.JacksonUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author WangHuan
 * @date 2021年4月14日
 */
@Slf4j
@Service
public class RocketMQServiceImpl implements RocketMQService {

    @Autowired
    public RocketMQTemplate rocketMQTemplate;

    @Autowired
    public RocketMQTemplate rocketMQOrderlyTemplate;

    private final DefaultIdentifierGenerator orderlyIdGenerator = new DefaultIdentifierGenerator();

    @PostConstruct
    public void init() {
        rocketMQOrderlyTemplate.setMessageQueueSelector((mqs, msg, arg) -> mqs.get(0));
    }

    @Override
    public void asyncSend(String destination, Object message) {
        rocketMQTemplate.asyncSend(destination, JacksonUtil.toJsonString(message), new SendCallback() {
            @Override
            public void onSuccess(SendResult sendResult) {
                // 发送失败
                if (!SendStatus.SEND_OK.equals(sendResult.getSendStatus())) {
                    log.error(destination + "发送失败..." + sendResult.getMsgId());
                }
                log.info(" {} ====>>> {}", destination, sendResult.getSendStatus());
            }

            @Override
            public void onException(Throwable e) {
                log.error(e.getMessage(), e);
            }
        });

    }

    @Override
    public void syncSendOrderly(String destination, Object message) {
        SendResult sendResult =  rocketMQOrderlyTemplate.syncSendOrderly(destination, JacksonUtil.toJsonString(message), orderlyIdGenerator.nextId(this).toString());
        log.info(" {} ====>>> {}", destination, sendResult.getSendStatus());
    }

    @Override
    public void asyncSendOrderly(String destination, Object message) {
        rocketMQTemplate.asyncSendOrderly(destination, JacksonUtil.toJsonString(message), orderlyIdGenerator.nextId(this).toString(), new SendCallback() {
            @Override
            public void onSuccess(SendResult sendResult) {
                // 发送失败
                if (!SendStatus.SEND_OK.equals(sendResult.getSendStatus())) {
                    log.error(destination + "发送失败..." + sendResult.getMsgId());
                }
                log.info(" {} ====>>> {}", destination, sendResult.getSendStatus());
            }

            @Override
            public void onException(Throwable e) {
                log.error(e.getMessage(), e);
            }
        });
    }
}
