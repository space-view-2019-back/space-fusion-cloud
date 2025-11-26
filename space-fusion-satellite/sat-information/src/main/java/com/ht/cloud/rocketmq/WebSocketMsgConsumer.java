package com.ht.cloud.rocketmq;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.websocket.WebSocketSession;
import com.sf.core.utils.JacksonUtil;
import com.sf.mq.utils.DslJsonUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WebSocketMsgConsumer {

    @Autowired
    private RocketMQProperties rocketMqProperties;

    public void start() throws Exception {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(SatRocketMQGlobalConstant.CONSUMER_WEBSOCKET_PUSH_MSG_GROUP);
        consumer.setNamesrvAddr(rocketMqProperties.getNameServer());
        // 消费者去broker拉取消息时，一次拉取多少条
        consumer.setPullBatchSize(1024);
        // 消费线程数最大值
        consumer.setConsumeThreadMin(1);
        consumer.setConsumeThreadMax(2);
        // 单队列并行消费允许的最大跨度取值范围
        consumer.setConsumeConcurrentlyMaxSpan(5000);
        // 是拉消息本地队列缓存消息最大数
        consumer.setPullThresholdForQueue(2500);
        // 广播模式,避免不同服务器上的用户丢失消息
        // consumer.setMessageModel(MessageModel.BROADCASTING);
        consumer.subscribe(SatRocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG, "*");
        consumer.setMessageListener((MessageListenerOrderly) (msgs, context) -> {
            for (Message msg : msgs) {
                try {
//                    WebSocketMessage message =   DslJsonUtil.deserialize(msg.getBody(),WebSocketMessage.class);
                    WebSocketMessage message = JacksonUtil.parseObject(new String(msg.getBody()), WebSocketMessage.class);
                    WebSocketSession.sendMessage(message);
                } catch (Exception e) {
                    log.error("存在推送错误的数据，跳过》》》", e);
                }
            }
            return ConsumeOrderlyStatus.SUCCESS;
        });
        consumer.start();
        log.info("WebSocketMsgConsumer  start");
    }

    @PostConstruct
    public void init() {
        try {
            start();
        } catch (Exception e) {
            log.info(e.getMessage(), e);
        }
    }
}
