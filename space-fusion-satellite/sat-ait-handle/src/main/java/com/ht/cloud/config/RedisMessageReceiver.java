package com.ht.cloud.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.model.bo.CommandInfo;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;

import com.ht.cloud.model.vo.instruction.InstructionJudgeLogs;
import com.ht.cloud.model.vo.instruction.InstructionLogs;
import com.ht.cloud.model.vo.redis.AitBatchParamVO;
import com.ht.cloud.model.vo.redis.AitParamVO;
import com.ht.cloud.model.vo.websocket.PushPackageDataVo;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.websocket.WebSocketSession;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;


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
            }else if(channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_SEND_COMMAND)
                || channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_COMMAND_CACK)
                || channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_JUDGE_RESULT)
            ){
                String[] dataInfos =  channel.split(StrUtil.COLON);
                ServiceUtil.instance.getCommandQueueThread().addData(new CommandInfo(jsonData,String.format("%s:%s:",dataInfos[0],dataInfos[1])));
            }else {
                log.info("{} data==>>> {} ",channel,jsonData);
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
        WebSocketMessage webSocketMessage = new WebSocketMessage(webSocketPushTypeEnum, pushPackageDataVo.getPackageId(), pushPackageDataVo);
        WebSocketSession.sendMessage(webSocketMessage);
    }

}
