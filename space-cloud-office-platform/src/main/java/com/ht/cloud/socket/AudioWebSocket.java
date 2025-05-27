package com.ht.cloud.socket;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.model.dto.ding.DingRobotConfigDTO;
import com.ht.cloud.model.dto.meeting.AIMeetingAudioDTO;
import com.ht.cloud.model.dto.meeting.stream.AudioStreamHandleDTO;
import com.ht.cloud.service.IBAiMeetingAudioService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


@ServerEndpoint("/socket/office-audio")
@Component
@Slf4j
public class AudioWebSocket {

    public static Map<String, AIMeetingAudioDTO> USER_MEETING_AUDIO_MAP = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session) {
        String loginId = getUserId(session);
        USER_MEETING_AUDIO_MAP.computeIfAbsent(loginId, id -> {
            // 用户名ID+随机ID
            String storagePath =  SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.REMOTE_AUDIO_FILE_CFG, RemoteFileCfg.class).getStoragePath();
            String filePath = storagePath+String.format("office-audio-%s-%s.wav", loginId, IdUtil.getSnowflakeNextId());
            SpringUtil.getBean(IRedisService.class).convertAndSend(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_STREAM_HANDLE,AudioStreamHandleDTO.makeStart(loginId));
            log.info("开始实时语音记录{}",filePath);
            return AIMeetingAudioDTO.make(filePath,Long.parseLong(loginId),session);
        });
    }

    @OnMessage
    public void onMessage(Session session, byte[] message) throws IOException {
        String loginId = getUserId(session);
        USER_MEETING_AUDIO_MAP.get(loginId).write(message);
        SpringUtil.getBean(IRedisService.class).convertAndSend(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_STREAM_HANDLE,AudioStreamHandleDTO.makeProcess(loginId,message));
    }

    private String validAuthToken(Session session){
        Map<String,String>  paramMap = CommonUtil.httpParamsToMap(session.getQueryString());
        String authInfo = paramMap.get("auth");
        if(StrUtil.isBlank(authInfo)){
            throw  new InvalidParamException("socket 授权异常");
        }
        return authInfo;
    }

    private String getUserId(Session session) {
        String authInfo = validAuthToken(session);
        try {
            return SpaceFusionStpUtil.getLoginId(authInfo);
        } catch (Exception e) {
        }
        throw  new InvalidParamException("socket 授权解析异常");
    }


    @OnMessage
    public void onTextMessage(Session session, String text) throws IOException {
        if (text.contains("END")) {
            handleClose(session);
        }
    }

    @OnClose
    public void onClose(Session session) {
        handleClose(session);
    }

    public void handleClose(Session session){
        String loginId = getUserId(session);
        AIMeetingAudioDTO audioDTO = USER_MEETING_AUDIO_MAP.remove(loginId);
        try {
            audioDTO.close();
        } catch (IOException e) {
            log.error("关闭异常",e);
        }
        SpringUtil.getBean(IRedisService.class).convertAndSend(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_STREAM_HANDLE,AudioStreamHandleDTO.makeEnd(loginId));
        log.info("实时语音记录关闭 ## {}",loginId);
        SpringUtil.getBean(IBAiMeetingAudioService.class).saveAudio(audioDTO.getAiMeetingAudio());
    }

}
