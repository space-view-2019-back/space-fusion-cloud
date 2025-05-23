package com.ht.cloud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.forest.ragflow.client.ChatCompletionClient;
import com.ht.cloud.forest.ragflow.model.ChatCompletionRequest;
import com.ht.cloud.forest.ragflow.model.ChatCompletionResponse;
import com.ht.cloud.forest.ragflow.model.ChatCompletionStreamResponse;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 知识库聊天补全API控制器
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库聊天补全API控制器", satellite = false)
@RequestMapping("/ragChatCompletion")
public class RagChatCompletionController {

    @Autowired
    private ChatCompletionClient chatCompletionClient;
    
    // 创建线程池用于异步保存聊天记录
    private final ExecutorService executor = Executors.newFixedThreadPool(5);
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // 聊天记录保存目录
    private static final String CHAT_DATA_DIR = "ragChatData";

    /**
     * 获取当前登录用户ID
     * @return 用户ID
     */
    private Long getCurrentUserId() {
        return Long.valueOf(SpaceFusionStpUtil.getLoginId().toString());
    }

    /**
     * 非流式聊天补全
     * @param chatId 聊天ID
     * @param request 聊天请求
     * @return 聊天响应
     */
    @SatPermission(apiDesc = "非流式聊天补全", satellite = false)
    @PostMapping("/completion")
    public CommonResponse<ChatCompletionResponse.Message> chatCompletion(
            @RequestParam("chatId") String chatId,
            @RequestBody ChatCompletionRequest request) {
        try {
            // 确保stream设置为false
            request.setStream(false);
            
            // 保存用户发送的消息到文件
            String userMessage = extractUserMessage(request);
            saveMessageToFile(chatId, "用户：" + userMessage);
            
            // 调用API
            ChatCompletionResponse response = chatCompletionClient.chatCompletion(chatId, request);
            
            // 异步保存AI的回复到文件
            if (response != null && response.getChoices() != null && !response.getChoices().isEmpty()) {
                ChatCompletionResponse.Message message = response.getChoices().get(0).getMessage();
                if (message != null && message.getContent() != null) {
                    saveMessageToFile(chatId, "大模型：" + message.getContent());
                    return CommonResponse.success(message);
                }
            }
            
            return CommonResponse.success(null);
        } catch (Exception e) {
            log.error("非流式聊天补全失败", e);
            return CommonResponse.error("聊天补全失败：" + e.getMessage());
        }
    }

    /**
     * 流式聊天补全
     * @param chatId 聊天ID
     * @param request 聊天请求
     * @param response HTTP响应对象
     */
    @SatPermission(apiDesc = "流式聊天补全", satellite = false)
    @PostMapping("/completionStream")
    public void chatCompletionStream(
            @RequestParam("chatId") String chatId,
            @RequestBody ChatCompletionRequest request,
            HttpServletResponse response) {
        try {
            // 确保stream设置为true
            request.setStream(true);
            
            // 保存用户发送的消息到文件
            String userMessage = extractUserMessage(request);
            saveMessageToFile(chatId, "用户：" + userMessage);
            
            // 设置响应头
            response.setContentType("text/event-stream");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("Connection", "keep-alive");
            
            PrintWriter writer = response.getWriter();
            
            // 调用流式API
            InputStream inputStream = chatCompletionClient.chatCompletionStream(chatId, request);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            
            // 用于累积完整的AI回复
            StringBuilder fullAiResponse = new StringBuilder();
            
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String data = line.substring(6);
                    
                    // 如果是最后一条消息，则结束流式响应
                    if (data.equals("[DONE]")) {
                        writer.write("data: [DONE]\n\n");
                        writer.flush();
                        break;
                    }
                    
                    try {
                        // 解析JSON数据
                        ChatCompletionStreamResponse streamResponse = objectMapper.readValue(data, ChatCompletionStreamResponse.class);
                        
                        // 处理数据块
                        if (streamResponse.getChoices() != null && !streamResponse.getChoices().isEmpty()) {
                            ChatCompletionStreamResponse.Delta delta = streamResponse.getChoices().get(0).getDelta();
                            if (delta != null && delta.getContent() != null) {
                                // 累积AI的完整回复
                                fullAiResponse.append(delta.getContent());
                                
                                // 将数据发送给客户端
                                writer.write("data: " + data + "\n\n");
                                writer.flush();
                                response.flushBuffer();
                            }
                        }
                    } catch (Exception e) {
                        log.error("解析流式响应失败", e);
                    }
                }
            }
            
            // 保存完整的AI回复到文件
            saveMessageToFile(chatId, "大模型：" + fullAiResponse.toString());
            
            reader.close();
            inputStream.close();
            
        } catch (Exception e) {
            log.error("流式聊天补全失败", e);
            try {
                response.setStatus(500);
                response.getWriter().write("错误：" + e.getMessage());
                response.getWriter().flush();
            } catch (IOException ioe) {
                log.error("写入错误响应失败", ioe);
            }
        }
    }

    /**
     * 从请求中提取用户消息
     * @param request 聊天请求
     * @return 用户消息内容
     */
    private String extractUserMessage(ChatCompletionRequest request) {
        List<ChatCompletionRequest.Message> messages = request.getMessages();
        if (messages != null && !messages.isEmpty()) {
            // 通常最后一条消息是用户的问题
            for (int i = messages.size() - 1; i >= 0; i--) {
                ChatCompletionRequest.Message message = messages.get(i);
                if ("user".equals(message.getRole())) {
                    return message.getContent();
                }
            }
        }
        return "";
    }

    /**
     * 保存消息到文件
     * @param chatId 聊天ID
     * @param message 消息内容
     */
    private void saveMessageToFile(String chatId, String message) {
        executor.submit(() -> {
            try {
                // 确保目录存在
                Path directoryPath = Paths.get(CHAT_DATA_DIR);
                if (!Files.exists(directoryPath)) {
                    Files.createDirectories(directoryPath);
                }
                
                // 构建文件路径
                Path filePath = directoryPath.resolve(chatId + ".txt");
                
                // 追加模式写入文件
                Files.write(
                    filePath, 
                    (message + System.lineSeparator() + System.lineSeparator()).getBytes(),
                    Files.exists(filePath) ? StandardOpenOption.APPEND : StandardOpenOption.CREATE
                );
                
            } catch (Exception e) {
                log.error("保存聊天记录失败: chatId={}", chatId, e);
            }
        });
    }
} 