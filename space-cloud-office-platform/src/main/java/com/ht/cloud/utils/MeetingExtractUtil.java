package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.dtflys.forest.http.ForestHeaderMap;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.model.vo.meeting.MeetingAudioVo;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.*;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class MeetingExtractUtil {

    private static String MODEL_API_KEY = "sk-629416a922ec4ab58443aa3f124882ca";
    private static String MODEL_HTTP_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1";

    public static final String EXT_CONSTANT_SUMMARY = "SUMMARY";
    public static final String EXT_CONSTANT_KEYWORDS = "KEYWORDS";
    public static final String EXT_CONSTANT_CHAPTER_OVERVIEWS = "CHAPTER_OVERVIEWS";
    public static final String EXT_CONSTANT_DISCUSSION_POINTS = "DISCUSSION_POINTS";
    public static final String EXT_CONSTANT_ACTION_ITEMS = "ACTION_ITEMS";
    public static final String EXT_CONSTANT_IMPORTANT_INSIGHTS = "IMPORTANT_INSIGHTS";

    public static void extract(BAiMeetingAudio meetingAudio) {
        if(!FileUtil.exist(meetingAudio.getHandleAiFilePath())){
            log.error("文件不存在");
            return;
        }
        String fileId =  meetingAudio.getQwFileId();
        if(StrUtil.isBlank(fileId)){
            fileId = callLAiUpload(meetingAudio.getHandleAiFilePath());
            meetingAudio.setQwFileId(fileId);
        }
        MeetingContentExtractDTO meetingContentExtractDTO = new MeetingContentExtractDTO();
        handleAiData(meetingContentExtractDTO,fileId,EXT_CONSTANT_SUMMARY, ResourceFileCacheUtil.getText("meeting-prompts/全文概要提示词.md"));
        handleAiData(meetingContentExtractDTO,fileId,EXT_CONSTANT_KEYWORDS, ResourceFileCacheUtil.getText("meeting-prompts/关键词提取提示词.md"));
        handleAiData(meetingContentExtractDTO,fileId,EXT_CONSTANT_CHAPTER_OVERVIEWS, ResourceFileCacheUtil.getText("meeting-prompts/章节速览提示词.md"));
        handleAiData(meetingContentExtractDTO,fileId,EXT_CONSTANT_DISCUSSION_POINTS, ResourceFileCacheUtil.getText("meeting-prompts/发言总结提示词.md"));
        handleAiData(meetingContentExtractDTO,fileId,EXT_CONSTANT_ACTION_ITEMS, ResourceFileCacheUtil.getText("meeting-prompts/待办事项提示词.md"));
        handleAiData(meetingContentExtractDTO,fileId,EXT_CONSTANT_IMPORTANT_INSIGHTS, ResourceFileCacheUtil.getText("meeting-prompts/要点回顾提示词.md"));
        log.info("{} 提示词回写完成",meetingAudio.getFileName());
        meetingAudio.setExtractResult(JacksonUtil.toJsonString(meetingContentExtractDTO));
    }

    public static  List<MeetingAudioVo> showMeetingContent(String filePath){

        List<MeetingAudioVo> meetingAudioVos = new ArrayList<>();
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] line1 = line.split("   "); //第1行  时间
                String line2 = reader.readLine();         //第2行  正文
                reader.readLine();                        //第3行  换行
                meetingAudioVos.add(new MeetingAudioVo(line1[1],line1[0],line2))  ;

            }
        }catch (Exception e){

        }
        return meetingAudioVos;
    }

    private  static int maxCallCount = 5;
    private static void handleAiData(MeetingContentExtractDTO dto, String fileId, String type, String userMessage, AtomicInteger callCount) {
        String content = callLAiModel(fileId, userMessage);
        AtomicBoolean isSuccess = new AtomicBoolean();
        if(StrUtil.isNotBlank(content)){
            int sIdx = content.indexOf("{"),eIdx = 0,calcIdx = 20;
            if(content.length() > 100){
                String subData = content.substring(content.length()-calcIdx);
                eIdx =  content.length() - calcIdx +  subData.lastIndexOf("}");
            } else{
                eIdx = content.lastIndexOf("}");
            }
            content = content.substring(sIdx,eIdx+1);
            MeetingContentExtractDTO jsonData = JacksonUtil.parseObject(content, MeetingContentExtractDTO.class);
            if(ObjectUtil.isNotNull(jsonData)){
                switch (type) {
                    case EXT_CONSTANT_SUMMARY -> {
                        dto.setSummary(jsonData.getSummary());
                        isSuccess.set(StrUtil.isNotBlank(dto.getSummary()));
                    }
                    case EXT_CONSTANT_KEYWORDS -> {
                        dto.setKeywords(jsonData.getKeywords());
                        isSuccess.set(CollectionUtil.isNotEmpty(dto.getKeywords()));
                    }
                    case EXT_CONSTANT_CHAPTER_OVERVIEWS -> {
                        dto.setChapterOverviews(jsonData.getChapterOverviews());
                        isSuccess.set(CollectionUtil.isNotEmpty(dto.getChapterOverviews()));
                    }
                    case EXT_CONSTANT_DISCUSSION_POINTS -> {
                        dto.setDiscussionPoints(jsonData.getDiscussionPoints());
                        isSuccess.set(CollectionUtil.isNotEmpty(dto.getDiscussionPoints()));
                    }
                    case EXT_CONSTANT_ACTION_ITEMS -> {
                        dto.setActionItems(jsonData.getActionItems());
                        isSuccess.set(CollectionUtil.isNotEmpty(dto.getActionItems()));
                    }
                    case EXT_CONSTANT_IMPORTANT_INSIGHTS -> {
                        dto.setImportantInsights(jsonData.getImportantInsights());
                        isSuccess.set(CollectionUtil.isNotEmpty(dto.getImportantInsights()));
                    }
                }
            }
            log.info("{}提取情况{}", type, isSuccess.get());
        }else {
            log.error("{} 调用失败",type);
        }
        if(!isSuccess.get()){
           if( callCount.incrementAndGet() > maxCallCount){
               log.error("{} 超过最大调用次数[{}]",type,maxCallCount);
               return;
           }else {
               handleAiData(dto, fileId, type, userMessage, callCount);
           }
        }
    }

    private static void handleAiData(MeetingContentExtractDTO dto, String fileId, String type, String userMessage) {
        handleAiData(dto, fileId, type, userMessage, new AtomicInteger(0));
    }



    /**
     *
     * @param srcFilePath   要读取的文件
     * @return
     */
    private static String callLAiUpload(String srcFilePath){
        // 创建客户端，使用环境变量中的API密钥
        OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(MODEL_API_KEY)
                .baseUrl(MODEL_HTTP_URL)
                .build();

        // 设置文件路径,请根据实际需求修改路径与文件名
        Path filePath = Paths.get(srcFilePath);
        // 创建文件上传参数
        FileCreateParams fileParams = FileCreateParams.builder()
                .file(filePath)
                .purpose(FilePurpose.of("file-extract"))
                .build();

        // 上传文件打印file-id
        FileObject fileObject = client.files().create(fileParams);
        return fileObject.id();
    }

    private static String callLAiModel(String fileId,String userMessage){
        // 创建客户端，使用环境变量中的API密钥
        OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(MODEL_API_KEY)
                .baseUrl(MODEL_HTTP_URL)
                .build();
        // 创建聊天请求
        ChatCompletionCreateParams chatParams = ChatCompletionCreateParams.builder()
                .addSystemMessage("You are a helpful assistant.")
                //请将 'file-fe-xxx'替换为您实际对话场景所使用的 file-id。
                .addSystemMessage("fileid://"+fileId)
                .addUserMessage(userMessage)
                .model("qwen-long")
                .build();
        log.info("开始提取{}",fileId);
        try {
            ChatCompletion chatCompletion = client.chat().completions().create(chatParams);
            return  chatCompletion.choices().getFirst().message().content().orElse(StrUtil.EMPTY);
        } catch (Exception e) {
            log.error(e.getMessage());
            return StrUtil.EMPTY;
        }
    }

    public static void main(String[] args) {
        String transcriptPath = "E:\\1\\新闻联播测试_transcript.txt";
//        String fileId = callLAiUpload(transcriptPath);
        String fileId = "file-fe-77e6f5d7d1ba4829969f10ad";
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/全文概要提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/关键词提取提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/发言总结提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/待办事项提示词.md")));
        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/章节速览提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/要点回顾提示词.md")));
    }

}
