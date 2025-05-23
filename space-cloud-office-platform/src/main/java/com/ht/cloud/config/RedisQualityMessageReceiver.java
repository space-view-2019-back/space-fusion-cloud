package com.ht.cloud.config;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.service.IBAiMeetingAudioService;
import com.ht.cloud.utils.MeetingExtractUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class RedisQualityMessageReceiver {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBAiMeetingAudioService aiMeetingAudioService;

    public void receiveMessage(String handleFile, String channel) {
        Object redObj =  redisService.hGet(OaRedisGlobalConstant.HASH_SMC_OA_OFFICE_AUDIO_HANDLE_QUEUE,handleFile);
        if(ObjectUtil.isNotNull(redObj)){
            //找到解析后的文件
            List<String> handleList  = JacksonUtil.jsonToList(redObj.toString(),String.class);
            Long audioId =  ServiceUtil.instance.getMeetingAudioFileMap().get(handleFile);
            VirtualThreadExecutorSingleton.getInstance().execute(()->{
                //调用AI进行关键词提取
                BAiMeetingAudio meetingAudio =  aiMeetingAudioService.getById(audioId);
                MeetingExtractUtil.extract(meetingAudio);
                aiMeetingAudioService.lambdaUpdate()
                        .set(BAiMeetingAudio::getQwFileId,meetingAudio.getQwFileId())
                        .set(BAiMeetingAudio::getHandleFilePath,handleList.getFirst())
                        .set(BAiMeetingAudio::getHandleAiFilePath,handleList.getLast())
                        .set(BAiMeetingAudio::getHandleEndAt,LocalDateTime.now())
                        .set(BAiMeetingAudio::getExtractResult,meetingAudio.getExtractResult())
                        .set(BAiMeetingAudio::getId,meetingAudio.getId())
                        .update();
            });
        }
    }
}
