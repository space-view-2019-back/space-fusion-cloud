package com.ht.cloud.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;

import com.ht.cloud.model.vo.redis.AitBatchParamVO;
import com.ht.cloud.model.vo.redis.AitParamVO;
import com.ht.cloud.model.vo.websocket.PushPackageDataVo;
import com.ht.cloud.websocket.WebSocketSession;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


@Slf4j
@Component
public class RedisMessageReceiver {

    @Autowired
    private ObjectMapper objectMapper;


    public void receiveMessage(String payload, String channel) {

        try {
            String jsonData = objectMapper.readValue(payload, String.class);
            if(channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_TM_PARAM)){

                handleTmParam(jsonData,channel);
            }

        } catch (JsonProcessingException e) {
            log.error("{} 序列化失败 ... ", channel);
        }
    }

    private void handleTmParam(String jsonData, String channel) {
        String pushType = channel.substring(channel.length() - 2, channel.length());
        WebSocketPushTypeEnum webSocketPushTypeEnum = WebSocketPushTypeEnum.DELAY_PACKAGE;
        if (pushType.equals("48")) {
            webSocketPushTypeEnum = WebSocketPushTypeEnum.PACKAGE;
        }
        AitBatchParamVO aitPushVO = JacksonUtil.parseObject(jsonData, AitBatchParamVO.class);
        AitParamVO first = aitPushVO.getBatchData().getFirst();
        PushPackageDataVo pushPackageDataVo = new PushPackageDataVo(first);
        aitPushVO.getBatchData().forEach(pushPackageDataVo::add);
//            log.info("{} ### {}", pushPackageDataVo.getPackageId(),channel);
        WebSocketMessage webSocketMessage = new WebSocketMessage(webSocketPushTypeEnum, pushPackageDataVo.getPackageId(), JacksonUtil.toJsonString(pushPackageDataVo));
        WebSocketSession.sendMessage(webSocketMessage);
    }


}
