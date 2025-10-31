package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.dao.mapper.BAiMeetingAudioMapper;
import com.ht.cloud.model.dto.meeting.extract.*;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.MeetingExtractUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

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
    private RedissonClient redissonClient;

    @Autowired
    private IBMeetingAudioAnalyzeRecordService meetingAudioAnalyzeRecordService;

    @Autowired
    private BAiMeetingAudioMapper aiMeetingAudioMapper;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private IBMeetingRoomService meetingRoomService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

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

    @Override
    public void reExtract(AiMeetingReExtDTO extDTO) {
        BAiMeetingAudio meetingAudio =  getById(extDTO.getDataId());
        if(ObjectUtil.isNull(meetingAudio)){
            throw  new InvalidParamException("ID");
        }
        List<String> aiExtKey  = new ArrayList<>();
        String extRet = null;
        AtomicBoolean refBol = new AtomicBoolean(true);
        if(StrUtil.isNotBlank(extDTO.getType())){
            customDictService.getPromptsValue(extDTO.getType());
            aiExtKey.add(extDTO.getType());
            if(StrUtil.isNotBlank(meetingAudio.getExtractResult())){
                JSONObject jsonObject = JSONObject.parseObject(meetingAudio.getExtractResult());
                jsonObject.remove(extDTO.getType());
                extRet = jsonObject.toJSONString();
                meetingAudio.setExtractResultObj(JacksonUtil.parseObject(extRet,MeetingContentExtractDTO.class));
                refBol.set(MeetingExtractUtil.EXT_CONSTANT_MEETING_SUMMARY.equals(extDTO.getType()));
            }
        }
        lambdaUpdate()
                .set(BAiMeetingAudio::getExtractResult,extRet)
                .set(BAiMeetingAudio::getAiExtractAt,null)
                .set(refBol.get(),BAiMeetingAudio::getMeetingSummaryMd,null)
                .eq(BAiMeetingAudio::getId,meetingAudio.getId())
                .update();
        VirtualThreadExecutorSingleton.getInstance().execute(()->{
            RLock lock = redissonClient.getLock(OaRedisGlobalConstant.LOCK_MEETING_EXTRACT + meetingAudio.getId());
            if(lock.tryLock()){
                try{
                    extractHandle(meetingAudio,aiExtKey,refBol.get());
                }finally {
                    lock.unlock();
                }
            }
        });
    }

    private void extractHandle(BAiMeetingAudio meetingAudio,List<String> promptList,boolean extractMeetingSummary) {
        if (StrUtil.isBlank(meetingAudio.getQwFileId())) {
            //重新生成文件
            String aiFilePath = ServiceUtil.instance.getTempPath() + IdUtil.getSnowflakeNextId() + "ai_optimized.txt";
            log.info("重新生成AI文件==》》{}",aiFilePath);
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

        if(ObjectUtil.isNull(meetingAudio.getExtractResultObj())){
            meetingAudio.setExtractResultObj(new MeetingContentExtractDTO());
        }
        MeetingExtractUtil.extract(meetingAudio,promptList);
        lambdaUpdate()
                .set(BAiMeetingAudio::getAiExtractAt,LocalDateTime.now())
                .set(BAiMeetingAudio::getExtractResult,meetingAudio.getExtractResult())
                .set(BAiMeetingAudio::getQwFileId,meetingAudio.getQwFileId())
                .set(extractMeetingSummary,BAiMeetingAudio::getMeetingSummaryMd,generateMeetingSummaryMd(meetingAudio))
                .eq(BAiMeetingAudio::getId,meetingAudio.getId())
                .update();
    }

    @Override
    public String generateMeetingSummaryMd(BAiMeetingAudio meetingAudio){
        ExtractMeetingSummaryDTO meetingSummary = meetingAudio.getExtractResultObj().getMeetingSummary();
        if( ObjectUtil.isNull(meetingSummary)){
            return StrUtil.EMPTY;
        }
        BMeeting meeting = meetingService.getById(meetingAudio.getMeetingRecordId());
        StringBuilder md = new StringBuilder();
        if(ObjectUtil.isNotNull(meeting)){
            md.append("# ").append(meeting.getSubject()).append("\n\n");
            //2025年3月25日9:00-10:30
            String dataInfo =  LocalDateTimeUtil.format(meeting.getStartTime(),"YYYY年MM月dd日HH:mm")+" - "+LocalDateTimeUtil.format(meeting.getEndTime(),"HH:mm");
            md.append("- **会议时间**：").append(dataInfo).append("\n");

            BMeetingRoom meetingRoom = meetingRoomService.getById(meeting.getMeetingRoomId());
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

            md.append("- **会议地点**：").append(String.format("%s（%s）",meetingRoom.getName(),meetingRoom.getLocation())).append("\n");
            md.append("- **主持人**：").append(userBasicInfoVoMap.get(meeting.getHostUserId()).getNickname()).append("\n");


            String joinUsers =  StrUtil.join("、",JacksonUtil.jsonToList( meeting.getMeetingJoinUserIds(),Long.class).stream().map(item->{
                //
                if(userBasicInfoVoMap.containsKey(item)){
                    return userBasicInfoVoMap.get(item).getNickname();
                }
                return null;
            }).filter(StrUtil::isNotBlank).toList()) ;
            md.append("- **参会人员**：").append(joinUsers).append("\n");
        }

        md.append("- **记录人**：").append("星融联合平台AI助手").append("\n");
        md.append("\n");
        md.append("## 一、会议议题\n\n");
        for (int i = 0; i < meetingSummary.getAgenda().size(); i++) {
            md.append((i + 1)).append(". ").append(meetingSummary.getAgenda().get(i)).append("\n");
        }

        md.append("\n");
        md.append("## 二、会议内容\n\n");
        for (int i = 0; i < meetingSummary.getContent().size(); i++) {
            md
//                    .append((i + 1)).append(". ")
                    .append(meetingSummary.getContent().get(i)).append("\n");
        }

        md.append("\n");
        md.append("## 三、待办事项\n\n");
        md.append("| 序号 | 待办事项 | 完成形式 | 责任主体 | 完成时间 |\n");
        md.append("|------|----------|----------|----------|----------|\n");

        for (int i = 0; i < meetingSummary.getActionItems().size(); i++) {
            ExtractMeetingSummaryActionItemsDTO item = meetingSummary.getActionItems().get(i);
            md.append("| ").append(i + 1).append(" | ")
                    .append(item.getItem()).append(" | ")
                    .append(item.getForm()).append(" | ")
                    .append(item.getResponsible_department()).append(" | ")
                    .append(item.getDeadline()).append(" |\n");
        }
        return md.toString();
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
                extractDTO.getImportantInsights().stream().filter(item -> item.getUser().equals(contentDTO.getSrcData())).forEach(item -> {
                    item.setUser(contentDTO.getTarData());
                });
                //发言人换了，考虑AI提取的发言总结，也需要替换
                lambdaUpdate().eq(BAiMeetingAudio::getId, aiMeetingAudio.getId())
                        .set(BAiMeetingAudio::getExtractResult, JacksonUtil.toJsonString(extractDTO))
                        .set(BAiMeetingAudio::getQwFileId, null)
                        .set(BAiMeetingAudio::getHandleAiFilePath, null)
                        .update();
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

    @Override
    public void joinMeetingRecord(JoinMeetingRecordDTO joinMeetingRecordDTO) {
        lambdaUpdate().eq(BAiMeetingAudio::getId,joinMeetingRecordDTO.getAudioId())
                .set(BAiMeetingAudio::getMeetingRecordId,joinMeetingRecordDTO.getMeetingRecordId())
                .update();
    }

    private void validId(UpdateMeetingContentDTO contentDTO) {
        if (ObjectUtil.isNull(contentDTO.getId())) {
            throw new InvalidParamException("id");
        }
    }

}
