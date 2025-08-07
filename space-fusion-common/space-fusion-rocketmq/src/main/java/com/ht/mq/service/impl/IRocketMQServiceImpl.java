package com.ht.mq.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import com.ht.mq.service.IRocketMQService;
import com.ht.mq.utils.KryoUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-06-19
 **/
@Slf4j
@Service
public class IRocketMQServiceImpl implements IRocketMQService {

    @Autowired
    public RocketMQTemplate rocketMQTemplate;


    @Override
    public void syncSendOrderly(String destination, Object data) {
        SendResult sendResult=  rocketMQTemplate.syncSendOrderly(
                destination,
                KryoUtils.serialize(data),
                IdUtil.getSnowflakeNextIdStr());
        log.info("{} syncSendOrderly 发送结果 {} ",destination,sendResult.getSendStatus());
    }

    @Override
    public void syncBatchSendOrderly(String destination, List<?> dataList) {
        if(CollectionUtil.isEmpty(dataList)){
            return;
        }
        try {
            SendResult sendResult=  rocketMQTemplate.syncSendOrderly(destination, dataList.stream()
                    .map(data -> MessageBuilder.withPayload(KryoUtils.serialize(data)).build())
                    .toList(), IdUtil.getSnowflakeNextIdStr());
            log.info("{} syncBatchSendOrderly 发送结果 {} ",destination,sendResult.getSendStatus());
        } catch (Exception e) {
            String caused = e.getCause().getMessage();
            if (caused.contains("timeout")) {
                this.syncBatchSendOrderly(destination, dataList);
                return;
            }
            e.printStackTrace();
        }
    }

    @Override
    public void asyncSend(String destination, Object data) {
        rocketMQTemplate.asyncSend(destination, KryoUtils.serialize(data), new SendCallback() {
            @Override
            public void onSuccess(SendResult sendResult) {
                log.info("{} asyncSend 发送结果 {} ",destination,sendResult.getSendStatus());
            }

            @Override
            public void onException(Throwable e) {
                log.error(e.getMessage(), e);
            }
        });
    }

    @Override
    public void asyncSendOrderly(String destination, Object data) {
        rocketMQTemplate.asyncSendOrderly(destination, KryoUtils.serialize(data), IdUtil.getSnowflakeNextIdStr(), new SendCallback() {
            @Override
            public void onSuccess(SendResult sendResult) {
                log.info("{} asyncSendOrderly 发送结果 {} ",destination,sendResult.getSendStatus());
            }

            @Override
            public void onException(Throwable e) {
                log.error(e.getMessage(), e);
            }
        });
    }
}
