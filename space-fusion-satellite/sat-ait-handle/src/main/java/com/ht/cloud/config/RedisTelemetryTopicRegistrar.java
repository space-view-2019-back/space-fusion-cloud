package com.ht.cloud.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisTelemetryTopicRegistrar {

    public static String TOPIC_MTP_TM_PARAM = "MTP:TM:TM_PARAM:";
    public static String TOPIC_MTP_SEND_COMMAND = "MTP:MTP_SEND_COMMAND:";
    public static String TOPIC_MTP_COMMAND_CACK = "MTP:MTP_COMMAND_CACK:";
    public static String TOPIC_MTP_JUDGE_RESULT = "MTP:MTP_JUDGE_RESULT:";

    private final RedisMessageListenerContainer listenerContainer;
    private final MessageListenerAdapter testStreamListenerAdapter;

    public void subscribeTelemetryChannel(Object serialNum) {
        buildTopic(serialNum).forEach(topic->{
            listenerContainer.addMessageListener(testStreamListenerAdapter, new ChannelTopic(topic));
            log.info("已订阅遥测参数频道: {}", topic);
        });

    }

    public void unsubscribeTelemetryChannel(Object serialNum) {
        buildTopic(serialNum).forEach(topic->{
            listenerContainer.removeMessageListener(testStreamListenerAdapter, new ChannelTopic(topic));
            log.info("已取消订阅遥测参数频道: {}", topic);
        });
    }

    private List<String> buildTopic(Object serialNum) {
        return  List.of(
                String.format("%s%s:ALL:%s", TOPIC_MTP_TM_PARAM, serialNum,"48")
                ,String.format("%s%s:ALL:%s", TOPIC_MTP_TM_PARAM, serialNum,"49")
                ,String.format("%s%s", TOPIC_MTP_SEND_COMMAND, serialNum)
                ,String.format("%s%s", TOPIC_MTP_COMMAND_CACK, serialNum)
//                ,String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum,"48")
//                ,String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum,"49")
//                ,String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum,"50")
        ) ;
    }
}