package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.dao.mapper.BAiMeetingAudioMapper;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.ht.cloud.model.dto.meeting.extract.QueryAiMeetingDTO;
import com.ht.cloud.model.dto.meeting.extract.UpdateMeetingContentDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;
import com.ht.cloud.service.IBAiMeetingAudioService;
import com.ht.cloud.service.IBMeetingAudioAnalyzeRecordService;
import com.ht.cloud.utils.MeetingExtractUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-21
 */
@Slf4j
@Service
public class BAiMeetingAudioServiceImpl extends ServiceImpl<BAiMeetingAudioMapper, BAiMeetingAudio> implements IBAiMeetingAudioService {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBMeetingAudioAnalyzeRecordService meetingAudioAnalyzeRecordService;

    @Autowired
    private BAiMeetingAudioMapper aiMeetingAudioMapper;

    @Override
    public void saveAudio(BAiMeetingAudio aiMeetingAudio) {
        //先进行视频会议的保存
        save(aiMeetingAudio);
        extractAudio(aiMeetingAudio);
    }

    @Override
    public void extractAudio(BAiMeetingAudio aiMeetingAudio) {
        //先进行视频会议的保存
        aiMeetingAudio.setHandleAt(LocalDateTime.now());
        String redisVal = aiMeetingAudio.getFilePath();
        //通过redis 推送 到 python AI 进行文件音频流的处理,进行异步处理，
        redisService.convertAndSend(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_FILE_HANDLE,redisVal);
    }

    public void reExtract(Long audioId) {
        BAiMeetingAudio meetingAudio =  getById(audioId);
        if(ObjectUtil.isNull(meetingAudio)){
            throw  new InvalidParamException("ID");
        }
        lambdaUpdate()
                .set(BAiMeetingAudio::getExtractResult,meetingAudio.getExtractResult())
                .set(BAiMeetingAudio::getAiExtractAt,null)
                .eq(BAiMeetingAudio::getId,meetingAudio.getId())
                .update();
        VirtualThreadExecutorSingleton.getInstance().execute(()->{
            extractHandle(meetingAudio);
        });
    }

    private void extractHandle(BAiMeetingAudio meetingAudio) {
        File aiFile = new File(meetingAudio.getHandleAiFilePath());
        if (StrUtil.isBlank(meetingAudio.getHandleAiFilePath())
                || !aiFile.exists()) {
            //重新生成文件
            String aiFilePath = ServiceUtil.instance.getTempPath() + FileUtil.getPrefix(meetingAudio.getFileName()) + "ai_optimized.txt";
            List<BMeetingAudioAnalyzeRecord> meetingAudioAnalyzeRecordList = meetingAudioAnalyzeRecordService.lambdaQuery().eq(BMeetingAudioAnalyzeRecord::getAudioId, meetingAudio.getId())
                    .select(BMeetingAudioAnalyzeRecord::getSpeaker
                            , BMeetingAudioAnalyzeRecord::getAiTime
                            , BMeetingAudioAnalyzeRecord::getContent).orderByAsc(BMeetingAudioAnalyzeRecord::getId).list();
            // 写入文件
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(aiFilePath), StandardCharsets.UTF_8))) {
                for (BMeetingAudioAnalyzeRecord record : meetingAudioAnalyzeRecordList) {
                    // 写入时间,发言人
                    writer.write(String.format("%s%s：%s", record.getAiTime(), record.getSpeaker(), record.getContent()));
                    writer.newLine();
                }
                // 更新数据库中的文件路径
                meetingAudio.setHandleAiFilePath(aiFilePath);
            } catch (IOException e) {
                log.error("写入AI优化文件失败: " + e.getMessage(), e);
                throw new RuntimeException("写入AI优化文件失败", e);
            }
        }
        MeetingExtractUtil.extract(meetingAudio);
        lambdaUpdate()
                .set(BAiMeetingAudio::getAiExtractAt,LocalDateTime.now())
                .eq(BAiMeetingAudio::getId,meetingAudio.getId())
                .update();
    }

    @Override
    public Page<BAiMeetingAudio> listPage(QueryAiMeetingDTO queryDto) {
        return aiMeetingAudioMapper.listPage(queryDto);
    }

    @Override
    public CommonResponse<?> updateContent(UpdateMeetingContentDTO contentDTO) {
        BAiMeetingAudio aiMeetingAudio = getById(contentDTO.getAudioId());
        if (ObjectUtil.isNull(aiMeetingAudio)) {
            return CommonResponse.errorID();
        }
        switch (contentDTO.getType()) {
            case REPLACE_USER:
                // 单用户替换 - 替换指定用户的所有内容
                validId(contentDTO);
                meetingAudioAnalyzeRecordService.lambdaUpdate()
                        .eq(BMeetingAudioAnalyzeRecord::getId, contentDTO.getId())
                        .eq(BMeetingAudioAnalyzeRecord::getAudioId, aiMeetingAudio.getId())
                        .set(BMeetingAudioAnalyzeRecord::getSpeaker, contentDTO.getTarData())
                        .update();
                break;
            case REPLACE_ALL_USER:
                // 所有用户替换 - 将所有用户名替换为指定用户名
                meetingAudioAnalyzeRecordService.lambdaUpdate()
                        .eq(BMeetingAudioAnalyzeRecord::getAudioId, aiMeetingAudio.getId())
                        .eq(BMeetingAudioAnalyzeRecord::getSpeaker, contentDTO.getSrcData())
                        .set(BMeetingAudioAnalyzeRecord::getSpeaker, contentDTO.getTarData())
                        .update();
                MeetingContentExtractDTO extractDTO = JacksonUtil.parseObject(aiMeetingAudio.getExtractResult(), MeetingContentExtractDTO.class);
                extractDTO.getDiscussionPoints().stream().filter(item -> item.getUser().equals(contentDTO.getSrcData())).forEach(item -> {
                    item.setUser(contentDTO.getTarData());
                });
                //发言人换了，考虑AI提取的发言总结，也需要替换
                lambdaUpdate().eq(BAiMeetingAudio::getId, aiMeetingAudio.getId())
                        .set(BAiMeetingAudio::getExtractResult, JacksonUtil.toJsonString(extractDTO)).update();
                break;
            case REPLACE_LINE_CONTENT:
                validId(contentDTO);
                // 单行内容替换 - 替换指定序号的内容
                meetingAudioAnalyzeRecordService.lambdaUpdate()
                        .eq(BMeetingAudioAnalyzeRecord::getId, contentDTO.getId())
                        .eq(BMeetingAudioAnalyzeRecord::getAudioId, aiMeetingAudio.getId())
                        .set(BMeetingAudioAnalyzeRecord::getContent, contentDTO.getTarData())
                        .update();
                break;
            case REPLACE_ALL_CONTENT:
                // 批量替换 - 替换所有内容中的指定文本
                meetingAudioAnalyzeRecordService.replaceContent(contentDTO);
                break;
            default:
                return CommonResponse.error("不支持的操作类型");
        }
        return CommonResponse.success("更新成功");
    }

    private void validId(UpdateMeetingContentDTO contentDTO) {
        if (ObjectUtil.isNull(contentDTO.getId())) {
            throw new InvalidParamException("id");
        }
    }

}
