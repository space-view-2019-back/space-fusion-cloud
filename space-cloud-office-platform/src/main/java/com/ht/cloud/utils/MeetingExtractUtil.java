package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;
import com.ht.cloud.model.vo.meeting.MeetingAudioVo;
import com.ht.cloud.service.IDCustomDictService;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.*;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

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
    public static final String EXT_CONSTANT_MEETING_SUMMARY = "MEETING_SUMMARY";


    public static void extract(BAiMeetingAudio meetingAudio, boolean removeFile,boolean extractMeetingSummary) {
        String fileId =  meetingAudio.getQwFileId();
        if(StrUtil.isBlank(fileId)){
            File aiFile = new File(meetingAudio.getHandleAiFilePath());
            //10KB以下的，不进行提取
            if (!aiFile.exists() || aiFile.length() < 1024) {
                log.error("文件太小，无需进行提取");
                return;
            }
            fileId = callLAiUpload(meetingAudio.getHandleAiFilePath());
            meetingAudio.setQwFileId(fileId);
            if (removeFile) {
                aiFile.delete();
            }
        }

        // 1. 把类型常量和提示词路径放进 Map
        Map<String, String> promptMap = new java.util.HashMap<>(Map.of(
                EXT_CONSTANT_SUMMARY, SpringUtil.getBean(IDCustomDictService.class).getPromptsValue(EXT_CONSTANT_SUMMARY),
                EXT_CONSTANT_KEYWORDS, SpringUtil.getBean(IDCustomDictService.class).getPromptsValue(EXT_CONSTANT_KEYWORDS),
                EXT_CONSTANT_CHAPTER_OVERVIEWS,  SpringUtil.getBean(IDCustomDictService.class).getPromptsValue(EXT_CONSTANT_CHAPTER_OVERVIEWS),
                EXT_CONSTANT_DISCUSSION_POINTS,  SpringUtil.getBean(IDCustomDictService.class).getPromptsValue(EXT_CONSTANT_DISCUSSION_POINTS),
                EXT_CONSTANT_ACTION_ITEMS,  SpringUtil.getBean(IDCustomDictService.class).getPromptsValue(EXT_CONSTANT_ACTION_ITEMS),
                EXT_CONSTANT_IMPORTANT_INSIGHTS,  SpringUtil.getBean(IDCustomDictService.class).getPromptsValue(EXT_CONSTANT_IMPORTANT_INSIGHTS)
        ));

        if(extractMeetingSummary){
            promptMap.put(EXT_CONSTANT_MEETING_SUMMARY,  SpringUtil.getBean(IDCustomDictService.class).getPromptsValue(EXT_CONSTANT_MEETING_SUMMARY));
        }

        MeetingContentExtractDTO meetingContentExtractDTO = new MeetingContentExtractDTO();
        CountDownLatch countDownLatch = new CountDownLatch(promptMap.size());

        // 2. 遍历 map，任务并发处理
        String finalFileId = fileId;
        promptMap.forEach((type, promptPath) -> {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    handleAiData(
                            meetingContentExtractDTO,
                            finalFileId,
                            type,
                            ResourceFileCacheUtil.getText(promptPath)
                    );
                } finally {
                    countDownLatch.countDown();
                }
            });
        });
        // 3. 等待所有任务完成
        try {
            countDownLatch.await();
        } catch (InterruptedException e) {
            log.error("提示词多线程执行失败", e);
        }
        log.info("{} 提示词回写完成",meetingAudio.getFileName());
        meetingAudio.setExtractResult(JacksonUtil.toJsonString(meetingContentExtractDTO));
        meetingAudio.setExtractResultObj(meetingContentExtractDTO);
    }

    public static void extract(BAiMeetingAudio meetingAudio) {
        extract(meetingAudio, Boolean.TRUE, Boolean.TRUE);
    }

    public static void extract(BAiMeetingAudio meetingAudio,boolean extractMeetingSummary) {
        extract(meetingAudio, Boolean.TRUE,extractMeetingSummary);
    }

    public static  List<MeetingAudioVo> showMeetingContent(String filePath){

        List<MeetingAudioVo> meetingAudioVos = new ArrayList<>();
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8));
            String line;
            AtomicLong dataAtomic = new AtomicLong(0);
            while ((line = reader.readLine()) != null) {
                String[] line1 = line.split("   "); //第1行  时间
                String line2 = reader.readLine();         //第2行  正文
                reader.readLine();                        //第3行  换行
                Long seq = dataAtomic.addAndGet(3) - 1;
                meetingAudioVos.add(new MeetingAudioVo(seq, line1[1], line1[0], line2));
            }
        }catch (Exception e){

        }
        return meetingAudioVos;
    }

    public static List<BMeetingAudioAnalyzeRecord> extMeetingRecprd(String filePath, Long audioId) {
        List<BMeetingAudioAnalyzeRecord> meetingAudioVos = new ArrayList<>();
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8));
            String line;
            while (StrUtil.isNotBlank((line = reader.readLine()))) {
                String[] line1 = line.split("   "); //第1行  时间
                String line2 = reader.readLine();         //第2行  正文
                reader.readLine();                        //第3行  换行
                meetingAudioVos.add(getbMeetingAudioAnalyzeRecord(audioId, line1, line2));
            }
        } catch (Exception e) {

        }
        return meetingAudioVos;
    }


    private static BMeetingAudioAnalyzeRecord getbMeetingAudioAnalyzeRecord(Long audioId, String[] line1, String line2) {
        BMeetingAudioAnalyzeRecord meetingAudioAnalyzeRecord = new BMeetingAudioAnalyzeRecord(line1[0], line1[1], line2, audioId);
        meetingAudioAnalyzeRecord.setTimeIdx(Integer.parseInt(meetingAudioAnalyzeRecord.getTime().replaceAll(":", "")));
        String[] times = meetingAudioAnalyzeRecord.getTime().split(":");
        String aiTime = String.format("[%s:%s]", Integer.parseInt(times[0]) * 60 + Integer.parseInt(times[1]), Integer.parseInt(times[2]));
        meetingAudioAnalyzeRecord.setAiTime(aiTime);
        return meetingAudioAnalyzeRecord;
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
                    case EXT_CONSTANT_MEETING_SUMMARY -> {
                        dto.setMeetingSummary(jsonData.getMeetingSummary());
                        isSuccess.set(ObjectUtil.isNotNull(dto.getMeetingSummary()));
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
        String transcriptPath = "D:\\upload\\audio\\office-audio-1555462090354814970-1927920104211185664_transcript.txt";
//        String fileId = callLAiUpload(transcriptPath);
        String fileId = "file-fe-ab3053157dc14387ad93c03e";
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/全文概要提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/关键词提取提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/发言总结提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/待办事项提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/章节速览提示词.md")));
//        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/要点回顾提示词.md")));
        System.out.println(callLAiModel(fileId, ResourceFileCacheUtil.getText("meeting-prompts/会议纪要提示词.md")));
    }

}
