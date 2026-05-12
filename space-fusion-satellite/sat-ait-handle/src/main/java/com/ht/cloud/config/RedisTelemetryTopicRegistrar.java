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
    public static final String TOPIC_MTP_SEND_COMMAND = "MTP:MTP_SEND_COMMAND:";
    public static final String TOPIC_MTP_COMMAND_CACK = "MTP:MTP_COMMAND_CACK:";
    public static final String TOPIC_MTP_JUDGE_RESULT = "MTP:MTP_JUDGE_RESULT:";
    public static final String TOPIC_MTP_TM_FRAME = "MTP:TM:TM_FRAME:";
    public static final String TOPIC_MTP_TM_PACKAGE = "MTP:TM:TM_PACKAGE:";
    public static final String TOPIC_MTP_TM_FRAME_JUMP_ALERT = "MTP:TM:TM_FRAME:";

    private final RedisMessageListenerContainer listenerContainer;
    private final MessageListenerAdapter testStreamListenerAdapter;

    public void subscribeTelemetryChannel(Long serialNum) {
        log.info("已订阅遥测参数频道: {}", serialNum);
        buildTopic(serialNum).forEach(topic->{
            listenerContainer.addMessageListener(testStreamListenerAdapter, new ChannelTopic(topic));
        });
    }

    public void subscribeTelemetryPackageChannel(Long serialNum,String pkgCode) {
        log.info("订阅遥测包频道: {}#{}", serialNum,pkgCode);
        buildPackageTopic(serialNum,pkgCode).forEach(topic->{
            listenerContainer.addMessageListener(testStreamListenerAdapter, new ChannelTopic(topic));
        });
    }

    public void unsubscribeTelemetryChannel(Long serialNum) {
        log.info("取消订阅遥测参数频道: {}", serialNum);
        buildTopic(serialNum).forEach(topic->{
            listenerContainer.removeMessageListener(testStreamListenerAdapter, new ChannelTopic(topic));
        });
    }


    private List<String> buildPackageTopic(Long serialNum,String pkgCode) {
        return  List.of(
                String.format("%s%s:%s:%s", TOPIC_MTP_TM_PACKAGE, serialNum,pkgCode,"48")
                ,String.format("%s%s:%s:%s", TOPIC_MTP_TM_PACKAGE, serialNum,pkgCode,"49")
        ) ;
    }


    private List<String> buildTopic(Long serialNum) {
        return  List.of(
                String.format("%s%s:ALL:%s", TOPIC_MTP_TM_PARAM, serialNum,"48")
                ,String.format("%s%s:ALL:%s", TOPIC_MTP_TM_PARAM, serialNum,"49")
                ,String.format("%s%s:FRAME_JUMP_ALERT", TOPIC_MTP_TM_FRAME_JUMP_ALERT, serialNum)
                ,String.format("%s%s", TOPIC_MTP_SEND_COMMAND, serialNum)
                ,String.format("%s%s", TOPIC_MTP_COMMAND_CACK, serialNum)
                ,String.format("%s%s", TOPIC_MTP_TM_FRAME, serialNum)
                ,String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum,"48")
                ,String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum,"49")
                ,String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum,"50")
        ) ;
    }
}