package com.ht.cloud.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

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

    public void subscribeTelemetryChannel(List<Long> serialNums) {
        log.info("已订阅遥测参数频道: {}", serialNums);
        listenerContainer.addMessageListener(testStreamListenerAdapter, buildTopic(serialNums).stream().map(ChannelTopic::new).toList());
    }

    public void subscribeTelemetryPackageChannel(Long serialNum, List<String> pkgCodes) {
        log.info("订阅遥测包频道: {}#{}", serialNum, pkgCodes);
        listenerContainer.addMessageListener(testStreamListenerAdapter, buildPackageTopic(serialNum, pkgCodes).stream().map(ChannelTopic::new).toList());
    }

    private List<String> buildPackageTopic(Long serialNum, List<String> pkgCodes) {
        List<String> topics = new ArrayList<>();
        pkgCodes.forEach(pkgCode -> {
            topics.add(String.format("%s%s:%s:%s", TOPIC_MTP_TM_PACKAGE, serialNum, pkgCode, "48"));
            topics.add(String.format("%s%s:%s:%s", TOPIC_MTP_TM_PACKAGE, serialNum, pkgCode, "49"));

        });
        return topics;
    }


    private List<String> buildTopic(List<Long> serialNums) {
        List<String> topics = new ArrayList<>();

        serialNums.forEach(serialNum -> {
            topics.add(String.format("%s%s:ALL:%s", TOPIC_MTP_TM_PARAM, serialNum, "48"));
            topics.add(String.format("%s%s:ALL:%s", TOPIC_MTP_TM_PARAM, serialNum, "49"));
            topics.add(String.format("%s%s", TOPIC_MTP_TM_FRAME, serialNum));
            topics.add(String.format("%s%s:FRAME_JUMP_ALERT", TOPIC_MTP_TM_FRAME_JUMP_ALERT, serialNum));
            topics.add(String.format("%s%s", TOPIC_MTP_SEND_COMMAND, serialNum));
            topics.add(String.format("%s%s", TOPIC_MTP_COMMAND_CACK, serialNum));
            topics.add(String.format("%s%s", TOPIC_MTP_COMMAND_CACK, serialNum));
            topics.add(String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum, "48"));
            topics.add(String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum, "49"));
            topics.add(String.format("%s%s:%s", TOPIC_MTP_JUDGE_RESULT, serialNum, "50"));
        });
        return topics;
    }
}