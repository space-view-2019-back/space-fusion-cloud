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
import java.util.Objects;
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
               throw new InvalidParamException("写入AI优化文件失败", e);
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
            md.append("- **主持人**：").append(Objects.nonNull(meeting.getHostUserId()) && Objects.nonNull(userBasicInfoVoMap.get(meeting.getHostUserId())) ? userBasicInfoVoMap.get(meeting.getHostUserId()).getNickname() : "").append("\n");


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

    public static void main(String[] args) {
        String json = "{\"MEETING_SUMMARY\":{\"AGENDA\":[\"星云考试系统全链路功能优化与界面交互升级验收\",\"星云考评系统绩效管理体系与人事档案数字化建设汇报\",\"星云培训系统课程资源管理与多媒体兼容性提升研讨\",\"AIT判读管理功能规划与移动端安全接入方案确认\",\"卫星运管系统下阶段研发任务与动态响应机制部署\"],\"CONTENT\":[\"会议详细听取并审查了星云考试系统的全链路功能优化与界面交互升级情况。针对题库管理模块，会议强调须建立标准化的分类管理机制，支持用户对题库进行层级化编辑与排序，并通过引入标准模板解析功能，实现试题的高效导入与在线预览编辑，确保题库资源的有序组织与快速检索。在试卷管理方面，会议要求完善灵活组卷逻辑，支持管理员根据单选、多选、判断等题型设定比例与分值规则，并配置及格分数线与考试时长，以满足不同业务场景的考核需求。关于考试任务执行，会议明确了全流程自动化管理的必要性，系统须在考试开始前5分钟自动触发通知，并对缺考或不及格人员实施自动提醒，同时完善补考范围设置功能。此外，会议确认了用户界面的视觉升级方案，重点完成了题库中心、试卷管理及考试任务页面的白色主题设计与Dialog样式更新，优化了难易程度卡片的信息展示，旨在提升系统的易用性与视觉一致性。\",\"会议重点研讨了星云考评系统的绩效管理体系构建与人事档案数字化建设进展。在绩效管理方面，会议要求建立精细化的指标管理体系，支持对考核指标进行分类分级维护，明确指标编号、分值范围及适用岗位，并基于此构建标准化的考核模板，以提升绩效考核的规范性。会议详细梳理了考核计划的执行流程，确立了包含自评、指定人考评及上级考评在内的多维度评价机制，并设定了相应的权重比例，系统须实现对评分进度的实时监控与异常催办，确保考核工作的时效性。同时，会议强调了人事档案管理的数字化转型要求，须完善花名册管理功能，实现员工基础信息、岗位关系的动态维护，并建立合同档案、荣誉档案及员工证书的电子化管理模块，支持各类档案的新增、查询与编辑，为人才评估与人力资源规划提供坚实的数据支撑。\",\"会议评估了星云培训系统的课程资源管理能力及多媒体兼容性提升方案。针对企业培训资源多样化的特点，会议要求强化课程分类管理功能，支持对培训内容进行结构化排序与检索，确保知识体系的条理清晰。在课程内容管理方面，会议明确系统须具备强大的多格式文件兼容能力，除了支持PPT、Word、PDF等常规文档外，还必须全面适配MP3、WAV、FLAC、OGG、AAC等多种主流及专业音视频格式，以满足不同培训素材的上传与在线播放需求。会议强调，系统应打通课程发布与学员学习的闭环流程，管理员发布课程后，受训人员应能即时在学习平台查看并进行学习，同时系统需对学习进度进行有效追踪。此外，结合界面优化专项，会议决定同步推进培训模块的白色主题设计，确保整体用户体验的统一性。\",\"会议审议了AIT判读管理功能的规划设计及移动端安全接入方案。针对AIT判读管理，会议决定新增专门的管理页面，并持续优化卡片信息展示逻辑，采用白色主题设计风格，以提升数据判读的直观性和操作效率。在公共设施接入方面，会议重点讨论了商密网环境下的移动办公需求，明确须攻克技术难点，实现支持商密网用户的手机端安全登录功能，确保在保障信息安全的前提下提升办公灵活性。此外，会议还对卫星运管系统的研发模式进行了探讨，鉴于研发节点不固定且存在临时任务插入的实际情况，会议要求建立灵活的敏捷开发机制，以实际工作需求为导向动态调整研发资源，确保系统研发能够快速响应业务变化，同时无需部门解决额外疑难点，保持当前稳健的研发态势。\"],\"ACTION_ITEMS\":[{\"ITEM\":\"完成星云考试系统题库与试卷管理功能模块部署\",\"FORM\":\"系统\",\"RESPONSIBLE_DEPARTMENT\":\"千星大数据运管中心\",\"DEADLINE\":\"待定\"},{\"ITEM\":\"落实星云考评系统绩效指标库与多维度评价流程上线\",\"FORM\":\"系统\",\"RESPONSIBLE_DEPARTMENT\":\"千星大数据运管中心\",\"DEADLINE\":\"待定\"},{\"ITEM\":\"完善人事档案（合同、荣誉、证书）电子化管理模块\",\"FORM\":\"系统\",\"RESPONSIBLE_DEPARTMENT\":\"千星大数据运管中心\",\"DEADLINE\":\"待定\"},{\"ITEM\":\"实现星云培训系统多格式音视频兼容与课程分类功能\",\"FORM\":\"系统\",\"RESPONSIBLE_DEPARTMENT\":\"千星大数据运管中心\",\"DEADLINE\":\"待定\"},{\"ITEM\":\"完成商密网移动端安全登录功能开发\",\"FORM\":\"系统\",\"RESPONSIBLE_DEPARTMENT\":\"千星大数据运管中心\",\"DEADLINE\":\"待定\"},{\"ITEM\":\"执行AIT判读管理页面及全平台白色主题UI更新\",\"FORM\":\"系统\",\"RESPONSIBLE_DEPARTMENT\":\"千星大数据运管中心\",\"DEADLINE\":\"待定\"},{\"ITEM\":\"推进卫星运管系统敏捷研发任务\",\"FORM\":\"系统\",\"RESPONSIBLE_DEPARTMENT\":\"千星大数据运管中心\",\"DEADLINE\":\"下月\"}]}}";
        ExtractMeetingSummaryDTO meetingSummary = JacksonUtil.parseObject(json, MeetingContentExtractDTO.class).getMeetingSummary();
        StringBuilder md = new StringBuilder();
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
        System.out.println(md.toString());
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
