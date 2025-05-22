package com.ht.cloud.utils;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.*;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;

@Slf4j
public class MeetingExtractUtil {

    private static String MODEL_API_KEY = "sk-629416a922ec4ab58443aa3f124882ca";
    private static String MODEL_HTTP_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1";


    // private static MeetingContentExtractDTO extract(BAiMeetingAudio meetingAudio) {
    //
    //    String userMsg =   StrUtil.join("\n",ResourceFileCacheUtil.getText("meeting-prompts/全文概要提示词.md")
    //             ,ResourceFileCacheUtil.getText("meeting-prompts/关键词提取提示词.md")
    //             ,ResourceFileCacheUtil.getText("meeting-prompts/发言总结提示词.md")
    //             ,ResourceFileCacheUtil.getText("meeting-prompts/待办事项提示词.md")
    //             ,ResourceFileCacheUtil.getText("meeting-prompts/章节速览提示词.md")
    //     );
    //
    //     String aiResRet = callLAiModel(meetingAudio.getAudioTransPath(),userMsg);
    //     MeetingContentExtractDTO meetingContentExtractDTO = new MeetingContentExtractDTO();
    //
    //     // MeetingContentExtractDTO.getExtData()
    //     return meetingContentExtractDTO;
    // }


    /**
     *
     * @param srcFilePath   要读取的文件
     * @param userMessage   用户提示词
     * @return
     */
    private static String callLAiModel(String srcFilePath, String userMessage) {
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
        String fileId = fileObject.id();

        // 创建聊天请求
        ChatCompletionCreateParams chatParams = ChatCompletionCreateParams.builder()
                // 请将 'file-fe-xxx'替换为您实际对话场景所使用的 file-id。
                .addSystemMessage("fileid://" + fileId)
                .addUserMessage(userMessage)
                .model("qwen-long-latest")
                .build();

        System.out.println(LocalDateTime.now());
        ChatCompletion chatCompletion = client.chat().completions().create(chatParams);
        return chatCompletion.choices().getFirst().message().content().orElse(StrUtil.EMPTY);
    }

    public static void main(String[] args) {
        String transcriptPath = "E:\\语音分离测试\\星联融合平台-星云办公平台-星云会议系统 业务调研_ai_optimized.txt";
        System.out.println(callLAiModel(transcriptPath, ResourceFileCacheUtil.getText("meeting-prompts/全文概要提示词.md")));
        System.out.println(callLAiModel(transcriptPath, ResourceFileCacheUtil.getText("meeting-prompts/关键词提取提示词.md")));
        System.out.println(callLAiModel(transcriptPath, ResourceFileCacheUtil.getText("meeting-prompts/发言总结提示词.md")));
        System.out.println(callLAiModel(transcriptPath, ResourceFileCacheUtil.getText("meeting-prompts/待办事项提示词.md")));
        System.out.println(callLAiModel(transcriptPath, ResourceFileCacheUtil.getText("meeting-prompts/章节速览提示词.md")));
        System.out.println(callLAiModel(transcriptPath, ResourceFileCacheUtil.getText("meeting-prompts/要点回顾提示词.md")));
    }

}
