package com.ht.cloud.rocketmq;

import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.InstructionQueueMessage;
import com.ht.cloud.sender.InstructionSendCenter;
import com.ht.cloud.sender.InstructionUploadThread;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.JacksonUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class InstructionMessageConsumer {

    @Autowired
    private RocketMQProperties rocketMQProperties;

    public void start() throws Exception {
        DefaultMQPushConsumer consumer =
                new DefaultMQPushConsumer(SatRocketMQGlobalConstant.CONSUMER_INSTRUCTION_STATUS_MSG_GROUP);
        consumer.setNamesrvAddr(rocketMQProperties.getNameServer());

        // 消费者去broker拉取消息时，一次拉取多少条
        consumer.setPullBatchSize(1024);
        // 消费线程数最大值
        consumer.setConsumeThreadMax(40);
        // 单队列并行消费允许的最大跨度取值范围
        consumer.setConsumeConcurrentlyMaxSpan(5000);
        // 是拉消息本地队列缓存消息最大数
        consumer.setPullThresholdForQueue(2500);
        consumer.subscribe(SatRocketMQGlobalConstant.TOPIC_INSTRUCTION_STATUS_MSG, "*");

        consumer.setMessageListener((MessageListenerConcurrently) (msgs, context) -> {
            for (Message msg : msgs) {
                // 返回失败消息会自行重发
                if (ObjectUtils.isNotEmpty(msg)) {
                    String data = new String(msg.getBody());
                    log.info("接收到数据==>> " + data);
                    InstructionQueueMessage queueMessage = JacksonUtil.parseObject(data, InstructionQueueMessage.class);
                    // 获取对应线程
                    InstructionUploadThread uploadThread = InstructionSendCenter.satIdSendThreadMap.get(queueMessage.getTelemetryPlanId());
                    switch (queueMessage.getThreadStatus()) {
                        case NORMAL:
                            /*如果队列是发送暂停状态，继续发送*/
                            if (ObjectUtils.isNotEmpty(uploadThread)) {
                                uploadThread.normalQueue("MQ-继续");
                            } else if (ObjectUtils.isEmpty(uploadThread)) {
                                uploadThread = new InstructionUploadThread(queueMessage);
                                VirtualThreadExecutorSingleton.getInstance().execute(uploadThread);
                            }
                            break;
                        case PAUSED:
                            if (ObjectUtils.isNotEmpty(uploadThread)) {
                                uploadThread.pausedQueue("MQ-暂停");
                            }
                            break;
                        case STOPPED:
                            if (ObjectUtils.isNotEmpty(uploadThread)) {
                                uploadThread.stopQueue("MQ-终止");
                            }
                        default:
                            break;
                    }
                }
            }
            return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
        });
        consumer.start();
        log.info("InstructionMessageConsumer  start");
    }

    @PostConstruct
    public void init() throws Exception {
        try {
            start();
        } catch (Exception e) {
            log.info(e.getMessage(), e);
        }
    }

}
