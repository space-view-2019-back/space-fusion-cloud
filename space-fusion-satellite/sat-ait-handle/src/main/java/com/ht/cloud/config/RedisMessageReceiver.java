package com.ht.cloud.config;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.model.bo.CommandInfo;
import com.ht.cloud.model.dto.redis.TelemetryFrameData;
import com.ht.cloud.model.dto.redis.TelemetryPackageData;
import com.ht.cloud.model.dto.socket.AitWebSocketMessage;
import com.ht.cloud.model.entity.BCodec;
import com.ht.cloud.model.enums.AitWebSocketTypeEnum;

import com.ht.cloud.model.vo.redis.AitBatchParamVO;
import com.ht.cloud.model.vo.redis.AitFrameDataVO;
import com.ht.cloud.model.vo.redis.AitPackageDataVO;
import com.ht.cloud.model.vo.redis.AitParamVO;
import com.ht.cloud.model.vo.websocket.PushPackageDataVo;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.websocket.WebSocketSession;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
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
            if (channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_TM_PARAM)) {
                handleTmParam(jsonData, channel);
            } else if (channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_SEND_COMMAND)
                    || channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_COMMAND_CACK)
                    || (channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_JUDGE_RESULT) && !channel.endsWith("FRAME_JUMP_ALERT"))
            ) {
                String[] dataInfos = channel.split(StrUtil.COLON);
                ServiceUtil.instance.getCommandQueueThread().addData(new CommandInfo(jsonData, String.format("%s:%s:", dataInfos[0], dataInfos[1])));
            } else if (channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_TM_FRAME)) {
                handleTmFrame(jsonData, channel);
            } else if (channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_TM_PACKAGE)) {
                handleTmPackage(jsonData, channel);
            } else if (channel.startsWith(RedisTelemetryTopicRegistrar.TOPIC_MTP_TM_FRAME_JUMP_ALERT)) {
                handleTmFrameJumpAlert(jsonData, channel);
            } else {
                log.info("{} data==>>> {} ", channel, jsonData);
            }
        } catch (JsonProcessingException e) {
            log.error("{} 序列化失败 ... ", channel);
        }
    }

    private void handleTmFrameJumpAlert(String jsonData, String channel) {
        log.info("handleTmFrameJumpAlert ==>> {}", jsonData);
    }


    private void handleTmPackage(String jsonData, String channel) {
        String pushType = channel.substring(channel.length() - 2);
        AitWebSocketTypeEnum webSocketPushTypeEnum = AitWebSocketTypeEnum.DELAY_PACKAGE_DATA;
        if (pushType.equals("48")) {
            webSocketPushTypeEnum = AitWebSocketTypeEnum.PACKAGE_DATA;
        }
        AitPackageDataVO aitPushVO = JacksonUtil.parseObject(jsonData, AitPackageDataVO.class);
        aitPushVO.transData();
        String pushCode  = String.format("%s_%s",aitPushVO.getStarCode(),aitPushVO.getTmPkgCode());
        AitWebSocketMessage webSocketMessage = new AitWebSocketMessage(webSocketPushTypeEnum, pushCode, aitPushVO);
        ServiceUtil.instance.getSatellitePackageDataMap().put(pushCode+"_"+webSocketMessage.getType(),aitPushVO);
        WebSocketSession.sendMessage(webSocketMessage);
    }


    private void handleTmFrame(String jsonData, String channel) {
        TelemetryFrameData telemetryFrameData = JacksonUtil.parseObject(jsonData, TelemetryFrameData.class);
        AitFrameDataVO aitFrameVO = telemetryFrameData.makeVo();
        Long satelliteId = ServiceUtil.instance.getSatCodeMap().get(telemetryFrameData.getStarCode());
        if(ObjectUtil.isNotNull(satelliteId)){
            BCodec codec = ServiceUtil.instance.getSatelliteFrameCodeMap().get(satelliteId);
            aitFrameVO.setSatelliteId(satelliteId);
            if(ObjectUtil.isNull(codec)){
                return;
            }
            String framePointHex = aitFrameVO.getTmFrameData()[Integer.parseInt(codec.getCodecValue())];
            aitFrameVO.setFrameIdx(HexUtil.hexToInt(framePointHex));
            aitFrameVO.valid(ServiceUtil.instance.getSatelliteFrameMap().get(satelliteId));
//            log.info("{} ### {}", channel, jsonData);
            AitWebSocketMessage webSocketMessage = new AitWebSocketMessage(AitWebSocketTypeEnum.FRAME,String.valueOf(codec.getParentGuid()), aitFrameVO);
            WebSocketSession.sendMessage(webSocketMessage);
        }
    }

    public static void main(String[] args) {
        System.out.println(HexUtil.hexToInt("FF"));
    }

    private void handleTmParam(String jsonData, String channel) {
        String pushType = channel.substring(channel.length() - 2);
        AitWebSocketTypeEnum webSocketPushTypeEnum = AitWebSocketTypeEnum.DELAY_PACKAGE;
        if (pushType.equals("48")) {
            webSocketPushTypeEnum = AitWebSocketTypeEnum.PACKAGE;
        }
        AitBatchParamVO aitPushVO = JacksonUtil.parseObject(jsonData, AitBatchParamVO.class);
        AitParamVO first = aitPushVO.getBatchData().getFirst();
        PushPackageDataVo pushPackageDataVo = new PushPackageDataVo(first);
        aitPushVO.getBatchData().forEach(pushPackageDataVo::add);
//            log.info("{} ### {}", pushPackageDataVo.getPackageId(),channel);
        AitWebSocketMessage webSocketMessage = new AitWebSocketMessage(webSocketPushTypeEnum, pushPackageDataVo.getPackageId(), pushPackageDataVo);
        WebSocketSession.sendMessage(webSocketMessage);

        if(AitWebSocketTypeEnum.PACKAGE.equals(webSocketPushTypeEnum)){
            pushPackageDataVo.getParamDataList().forEach(pushParamDataVo -> {
                pushParamDataVo.setSatelliteTime(pushPackageDataVo.getSatelliteTime());
                //推送自定义参数
                AitWebSocketMessage aitWebSocketMessage = new AitWebSocketMessage(AitWebSocketTypeEnum.CUSTOM_PARAM, pushParamDataVo.getParamId(), pushParamDataVo);
                WebSocketSession.sendMessage(aitWebSocketMessage);
            });
        }
    }

}
