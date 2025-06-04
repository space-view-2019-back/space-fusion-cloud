package com.ht.cloud.config;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.meeting.AIMeetingAudioDTO;
import com.ht.cloud.model.dto.meeting.stream.AudioStreamNotifyDTO;
import com.ht.cloud.socket.AudioWebSocket;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RedisAudioStreamNotifyMessageReceiver {

    public void receiveMessage(AudioStreamNotifyDTO streamNotifyDTO, String channel) {
        log.info("接收到文本消息推送 {}",streamNotifyDTO.toJson());
        AIMeetingAudioDTO aiMeetingAudioDTO = AudioWebSocket.USER_MEETING_AUDIO_MAP.get(streamNotifyDTO.getId());
        if(ObjectUtil.isNotNull(aiMeetingAudioDTO)){
            aiMeetingAudioDTO .addNotify(streamNotifyDTO);
        }
    }

}
