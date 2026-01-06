package com.ht.cloud.rocketmq;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSON;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBDingTalkRobotService;
import com.ht.cloud.service.IBSatelliteService;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @author AA
 * @date 2021/05/19
 */
@Slf4j
@Component
public class DingTalkMsgConsumer {

    @Autowired
    public IBDingTalkRobotService dingTalkRobotService;

    @Autowired
    public IBSatelliteService satelliteService;

    @Autowired
    private RocketMQProperties rocketMqProperties;

    public void start(BSatellite sat) throws Exception {

        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(SatRocketMQGlobalConstant.CONSUMER_DING_TALK_MSG_GROUP.concat(String.valueOf(sat.getId())));
        consumer.setNamesrvAddr(rocketMqProperties.getNameServer());
        // 消费者去broker拉取消息时，一次拉取多少条
        consumer.setPullBatchSize(1024);
        // 消费线程数最小大值
        consumer.setConsumeThreadMin(1);
        // 消费线程数最大值
        consumer.setConsumeThreadMax(2);
        // 单队列并行消费允许的最大跨度取值范围
        consumer.setConsumeConcurrentlyMaxSpan(5000);
        // 是拉消息本地队列缓存消息最大数
        consumer.setPullThresholdForQueue(2500);

        consumer.subscribe(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(sat.getId())), "*");

        consumer.setMessageListener(new MessageListenerOrderly() {
            @Override
            public ConsumeOrderlyStatus consumeMessage(List<MessageExt> msgs, ConsumeOrderlyContext context) {
                for (Message msg : msgs) {
//                    // 返回失败消息会自行重发
//                    if (ObjectUtil.isNull(msg)) {
//                        log.info("消息体为空直接返回成功，不做处理");
//                        return ConsumeOrderlyStatus.SUCCESS;
//                    }
//                    String msgBody = new String(msg.getBody());
//
//                    List<DingTalkMessage> messageList = new ArrayList<>();
//                    // 截取第一个字符串，判读是否为数组
//                    if (StrUtil.isLeftBracket(msgBody.substring(0, 1))) {
//                        messageList = JacksonUtil.jsonToList(msgBody, DingTalkMessage.class);
//                    } else {
//                        messageList.add(JacksonUtil.parseObject(msgBody, DingTalkMessage.class));
//                    }
//                    for (int index = 0, msgLength = messageList.size(); index < msgLength; index++) {
//                        DingTalkMessage message = messageList.get(index);
//                        // 检查实体格式
//                        if (message.isErrorMessage()) {
//                            log.error("message 格式错误，请检查" + JSON.toJSONString(message));
//                            return ConsumeOrderlyStatus.SUCCESS;
//                        }
//                        dingTalkRobotService.sendDingTalkMessage(message);
//                    }
                }
                return ConsumeOrderlyStatus.SUCCESS;
            }
        });
        log.info("钉钉机器人消费：{}", sat.getCnName());
        consumer.start();
    }

    @PostConstruct
    public void init() throws Exception {
        List<BSatellite> satList = satelliteService.lambdaQuery().eq(BSatellite::getStatus, true).list();
        BSatellite sysSatellite = new BSatellite();
        sysSatellite.setId(SatSystemGlobalConstant.SYS_SATELLITE_ID);
        sysSatellite.setCnName("系统监测");
        satList.add(sysSatellite);
        satList.forEach(sat -> {
//            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
//                try {
//                    start(sat);
//                } catch (Exception e) {
//                    log.info(e.getMessage(), e);
//                }
//            });
        });
        log.info("DingTalkMsgConsumer  start");
    }

}
