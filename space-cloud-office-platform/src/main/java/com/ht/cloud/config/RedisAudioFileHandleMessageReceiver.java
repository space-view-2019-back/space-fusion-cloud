package com.ht.cloud.config;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;
import com.ht.cloud.service.IBAiMeetingAudioService;
import com.ht.cloud.service.IBMeetingAudioAnalyzeRecordService;
import com.ht.cloud.utils.MeetingExtractUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class RedisAudioFileHandleMessageReceiver {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBAiMeetingAudioService aiMeetingAudioService;

    @Autowired
    private IBMeetingAudioAnalyzeRecordService meetingAudioAnalyzeRecordService;

    public void receiveMessage(String handleFile, String channel) {

        Object redObj =  redisService.get(OaRedisGlobalConstant.STR_SMC_OA_OFFICE_AUDIO_HANDLE_QUEUE+handleFile);
        if(ObjectUtil.isNotNull(redObj)){
            //找到解析后的文件
            List<String> handleList  = JacksonUtil.jsonToList(redObj.toString(),String.class);
            String transHandleFile = handleFile.replaceAll("\\\\\\\\", "\\\\");
            log.info("Redis 文件订阅信息 {}",transHandleFile);
            BAiMeetingAudio meetingAudio = aiMeetingAudioService.lambdaQuery().eq(BAiMeetingAudio::getFileName,FileUtil.getName(transHandleFile)).one();
            if(ObjectUtil.isNotNull(meetingAudio)){
                VirtualThreadExecutorSingleton.getInstance().execute(()->{
                    //调用AI进行关键词提取
//                BAiMeetingAudio meetingAudio =  aiMeetingAudioService.getById(audioId);
                    String path =  FileUtil.file(transHandleFile).getParent()+ File.separator;
                    meetingAudio.setHandleEndAt(LocalDateTime.now());
                    meetingAudio.setAiExtractAt(LocalDateTime.now());
                    meetingAudio.setHandleFilePath(path+handleList.getFirst());
                    meetingAudio.setHandleAiFilePath(path+handleList.getLast());
                    meetingAudioAnalyzeRecordService.lambdaUpdate().eq(BMeetingAudioAnalyzeRecord::getAudioId,meetingAudio.getId()).remove();
                    meetingAudioAnalyzeRecordService.saveBatch(MeetingExtractUtil.extMeetingRecprd(meetingAudio.getHandleFilePath(), meetingAudio.getId()));
                    meetingAudio.setExtractResultObj(new MeetingContentExtractDTO());
                    MeetingExtractUtil.extract(meetingAudio);
                    meetingAudio.setMeetingSummaryMd(aiMeetingAudioService.generateMeetingSummaryMd(meetingAudio));
                    aiMeetingAudioService.updateById(meetingAudio);
                });
            }
        }
    }

}
