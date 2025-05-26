package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.model.dto.meeting.AIMeetingAudioDTO;
import com.ht.cloud.model.dto.meeting.extract.QueryAiMeetingDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.dao.mapper.BAiMeetingAudioMapper;
import com.ht.cloud.service.IBAiMeetingAudioService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.utils.MeetingExtractUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.File;
import java.time.LocalDateTime;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-21
 */
@Service
public class BAiMeetingAudioServiceImpl extends ServiceImpl<BAiMeetingAudioMapper, BAiMeetingAudio> implements IBAiMeetingAudioService {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private BAiMeetingAudioMapper aiMeetingAudioMapper;


    @Override
    public void saveAudio(BAiMeetingAudio aiMeetingAudio) {
        //先进行视频会议的保存
        save(aiMeetingAudio);
        aiMeetingAudio.setHandleAt(LocalDateTime.now());
        String redisVal = aiMeetingAudio.getFilePath();
        ServiceUtil.instance.getMeetingAudioFileMap().put(redisVal,aiMeetingAudio.getId());
        //通过redis 推送 到 python AI 进行文件音频流的处理,进行异步处理，
        redisService.convertAndSend(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_HANDLE,redisVal);
    }

    public void reExtract(Long audioId) {
        BAiMeetingAudio meetingAudio =  getById(audioId);
        if(ObjectUtil.isNull(meetingAudio)){
            throw  new InvalidParamException("ID");
        }
        MeetingExtractUtil.extract(meetingAudio);
        lambdaUpdate()
                .set(BAiMeetingAudio::getExtractResult,meetingAudio.getExtractResult())
                .eq(BAiMeetingAudio::getId,meetingAudio.getId())
                .update();
    }

    @Override
    public Page<BAiMeetingAudio> listPage(QueryAiMeetingDTO queryDto) {
        return aiMeetingAudioMapper.listPage(queryDto);
    }

}
