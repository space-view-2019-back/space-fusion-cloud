package com.ht.cloud.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.forest.ragflow.client.SessionManagementClient;
import com.ht.cloud.forest.ragflow.model.SessionManagementRequest;
import com.ht.cloud.forest.ragflow.model.SessionManagementResponse;
import com.ht.cloud.model.dto.rag.ChatSessionDTO;
import com.ht.cloud.model.dto.rag.CreateSessionAnswerDTO;
import com.ht.cloud.model.entity.BRagUserChatAssistantSessionHistory;
import com.ht.cloud.model.entity.RRagUserChatAssistant;
import com.ht.cloud.model.entity.RRagUserChatAssistantSession;
import com.ht.cloud.service.IBRagUserChatAssistantSessionHistoryService;
import com.ht.cloud.service.IRRagUserChatAssistantService;
import com.ht.cloud.service.IRRagUserChatAssistantSessionService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 知识库会话管理控制器
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库会话管理控制器", satellite = false)
@RequestMapping("/ragSession")
public class RagSessionManagementController {

    @Autowired
    private IRRagUserChatAssistantService ragUserChatAssistantService;

    @Autowired
    private IRRagUserChatAssistantSessionService ragUserChatAssistantSessionService;

    @Autowired
    private IBRagUserChatAssistantSessionHistoryService ragUserChatAssistantSessionHistoryService;

    @Autowired
    private SessionManagementClient sessionManagementClient;
    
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
     * 创建聊天助手会话
     * @param chatId 聊天助手ID
     * @param request 创建会话请求
     * @return 创建会话响应
     */
    @SatPermission(apiDesc = "创建聊天助手会话", satellite = false)
    @PostMapping("/chats/createSession")
    public CommonResponse<SessionManagementResponse.SessionCreateResponseData> createChatSession(
            @RequestParam("chatId") String chatId,
            @RequestBody @Valid SessionManagementRequest.CreateSessionRequest request) {
        try {
            RRagUserChatAssistant ragUserChatAssistant = ragUserChatAssistantService.lambdaQuery().eq(RRagUserChatAssistant::getChatOutId, chatId).one();
            if (ragUserChatAssistant == null) {
                return CommonResponse.error("你的系统聊天助手不存在，请联系管理员！");
            }

            SessionManagementResponse response = sessionManagementClient.createChatSession(chatId, request);
            if (response.isSuccess()) {
                SessionManagementResponse.SessionCreateResponseData data = response.getData(SessionManagementResponse.SessionCreateResponseData.class);
                RRagUserChatAssistantSession ragUserChatAssistantSession = new RRagUserChatAssistantSession();
                ragUserChatAssistantSession.setChatOutId(chatId);
                ragUserChatAssistantSession.setSessionOutId(data.getId());
                ragUserChatAssistantSession.setChatAssistantId(ragUserChatAssistant.getId());
                ragUserChatAssistantSession.setCreateUserId(getCurrentUserId());
                ragUserChatAssistantSession.setCreateTime(LocalDateTime.now());
                ragUserChatAssistantSessionService.save(ragUserChatAssistantSession);
                try {
                    List<SessionManagementResponse.MessageData> messages = data.getMessages();
                    if (CollectionUtil.isNotEmpty(messages)) {
                        SessionManagementResponse.MessageData messageData = messages.get(0);
                        CreateSessionAnswerDTO createSessionAnswerDTO = new CreateSessionAnswerDTO();
                        createSessionAnswerDTO.setAnswer(messageData.getContent());
                        saveMessageJsonSync(chatId, data.getId(), null, null, JacksonUtil.toJsonString(createSessionAnswerDTO), SpaceFusionStpUtil.getLoginId());
                    }
                } catch (Exception e) {
                    log.error("保存聊天记录失败", e);
                }
                return CommonResponse.success(data);
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("创建聊天助手会话失败", e);
            return CommonResponse.error("创建聊天助手会话失败：" + e.getMessage());
        }
    }

    /**
     * 更新聊天助手会话
     * @param chatId 聊天助手ID
     * @param sessionId 会话ID
     * @param request 更新会话请求
     * @return 更新会话响应
     */
    @SatPermission(apiDesc = "更新聊天助手会话", satellite = false)
    @PostMapping("/chats/updateSession")
    public CommonResponse<SessionManagementResponse.SessionData> updateChatSession(
            @RequestParam("chatId") String chatId,
            @RequestParam("sessionId") String sessionId,
            @RequestBody @Valid SessionManagementRequest.UpdateSessionRequest request) {
        try {
            SessionManagementResponse response = sessionManagementClient.updateChatSession(chatId, sessionId, request);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getData(SessionManagementResponse.SessionData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("更新聊天助手会话失败", e);
            return CommonResponse.error("更新聊天助手会话失败：" + e.getMessage());
        }
    }

    /**
     * 获取聊天助手会话列表
     * @param chatId 聊天助手ID
     * @param page 页码
     * @param pageSize 每页数量
     * @param orderby 排序字段
     * @param desc 是否降序
     * @param name 会话名称筛选
     * @param id 会话ID筛选
     * @param userId 用户ID筛选
     * @return 会话列表响应
     */
    @SatPermission(apiDesc = "获取聊天助手会话列表", satellite = false)
    @PostMapping("/chats/listSessions")
    public CommonResponse<List<SessionManagementResponse.SessionData>> listChatSessions(
            @RequestParam("chatId") String chatId,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(value = "orderby", required = false) String orderby,
            @RequestParam(value = "desc", required = false) Boolean desc,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "userId", required = false) String userId) {
        try {
            SessionManagementResponse response = sessionManagementClient.listChatSessions(
                    chatId, page, pageSize, orderby, desc, name, id, userId);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getDataList(SessionManagementResponse.SessionData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("获取聊天助手会话列表失败", e);
            return CommonResponse.error("获取聊天助手会话列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取聊天助手会话列表（高级查询）
     * @param chatId 聊天助手ID
     * @param queryParams 查询参数Map
     * @return 会话列表响应
     */
    @SatPermission(apiDesc = "获取聊天助手会话列表（高级查询）", satellite = false)
    @PostMapping("/chats/listSessionsAdvanced")
    public CommonResponse<List<SessionManagementResponse.SessionData>> listChatSessionsAdvanced(
            @RequestParam("chatId") String chatId,
            @RequestBody(required = false) Map<String, Object> queryParams) {
        try {
            SessionManagementResponse response = sessionManagementClient.listChatSessions(chatId, queryParams);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getDataList(SessionManagementResponse.SessionData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("获取聊天助手会话列表失败", e);
            return CommonResponse.error("获取聊天助手会话列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取聊天助手会话列表和本地聊天记录
     * @param chatId 聊天助手ID
     * @param page 页码
     * @param pageSize 每页数量
     * @param orderby 排序字段
     * @param desc 是否降序
     * @param name 会话名称筛选
     * @param id 会话ID筛选
     * @param userId 用户ID筛选
     * @return 会话列表响应
     */
    @SatPermission(apiDesc = "获取聊天助手会话列表和本地聊天记录", satellite = false)
    @PostMapping("/chats/listSessionsLocalConversion")
    public CommonResponse<List<ChatSessionDTO>> listSessionsLocalConversion(
            @RequestParam("chatId") String chatId,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(value = "orderby", required = false) String orderby,
            @RequestParam(value = "desc", required = false) Boolean desc,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "userId", required = false) String userId) {
        try {
            SessionManagementResponse response = sessionManagementClient.listChatSessions(
                    chatId, page, pageSize, orderby, desc, name, id, userId);
            if (response.isSuccess()) {
                List<SessionManagementResponse.SessionData> dataList = response.getDataList(SessionManagementResponse.SessionData.class);
                if(CollectionUtil.isNotEmpty(dataList)){
                    List<String> sessionOutIds = dataList.stream().map(SessionManagementResponse.SessionData::getId).collect(Collectors.toList());
                    List<BRagUserChatAssistantSessionHistory> assistantSessionHistorieList = ragUserChatAssistantSessionHistoryService.lambdaQuery().in(BRagUserChatAssistantSessionHistory::getSessionOutId, sessionOutIds).list();
                    if(CollectionUtil.isNotEmpty(assistantSessionHistorieList)){
                        // 根据sessionOutId进行分组
                        Map<String, List<BRagUserChatAssistantSessionHistory>> sessionOutIdGroupMap = assistantSessionHistorieList.stream().collect(Collectors.groupingBy(BRagUserChatAssistantSessionHistory::getSessionOutId));
                        List<ChatSessionDTO> chatSessionDTOList = new ArrayList<>();
                        // 复制dataList数据到chatSessionDTOList中，并且根据sessionOutId拿到分组的List<BRagUserChatAssistantSessionHistory>
                        for (SessionManagementResponse.SessionData sessionData : dataList) {
                            ChatSessionDTO chatSessionDTO = new ChatSessionDTO();
                            BeanUtil.copyProperties(sessionData, chatSessionDTO);
                            List<BRagUserChatAssistantSessionHistory> ragUserChatAssistantSessionHistoryList = sessionOutIdGroupMap.get(sessionData.getId());
                            chatSessionDTO.setMessagesList(CollectionUtil.isNotEmpty(ragUserChatAssistantSessionHistoryList) ? ragUserChatAssistantSessionHistoryList : getEmptyHistory(chatId, sessionData.getId()));
                            chatSessionDTOList.add(chatSessionDTO);
                        }
                        return CommonResponse.success(chatSessionDTOList);
                    } else {
                        List<ChatSessionDTO> chatSessionDTOList = new ArrayList<>();
                        for (SessionManagementResponse.SessionData sessionData : dataList) {
                            ChatSessionDTO chatSessionDTO = new ChatSessionDTO();
                            BeanUtil.copyProperties(sessionData, chatSessionDTO);
                            chatSessionDTO.setMessagesList(new ArrayList<>());
                            chatSessionDTOList.add(chatSessionDTO);
                        }
                        return CommonResponse.success(chatSessionDTOList);
                    }
                }
                return CommonResponse.success(new ArrayList<>());
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("获取聊天助手会话列表和本地聊天记录失败", e);
            return CommonResponse.error("获取聊天助手会话列表和本地聊天记录失败：" + e.getMessage());
        }
    }


    /**
     * 兼容没历史记录的会话
     * @param chatId
     * @param sessionId
     * @return
     */
    private List<BRagUserChatAssistantSessionHistory> getEmptyHistory(String chatId, String sessionId){
        BRagUserChatAssistantSessionHistory ragUserChatAssistantSessionHistory = new BRagUserChatAssistantSessionHistory();
        ragUserChatAssistantSessionHistory.setChatOutId(chatId);
        ragUserChatAssistantSessionHistory.setSessionOutId(sessionId);
        ragUserChatAssistantSessionHistory.setAskQuestionOutId(null);
        ragUserChatAssistantSessionHistory.setQuestionContent(null);
        CreateSessionAnswerDTO createSessionAnswerDTO = new CreateSessionAnswerDTO();
        createSessionAnswerDTO.setAnswer("你好！ 我是你的助理，有什么可以帮到你的吗？");
        ragUserChatAssistantSessionHistory.setAnswerJson(JacksonUtil.toJsonString(createSessionAnswerDTO));
        return new ArrayList<>(Collections.singletonList(ragUserChatAssistantSessionHistory));
    }

    /**
     * 删除聊天助手会话
     * @param chatId 聊天助手ID
     * @param request 删除会话请求
     * @return 删除会话响应
     */
    @SatPermission(apiDesc = "删除聊天助手会话", satellite = false)
    @PostMapping("/chats/deleteSessions")
    public CommonResponse<?> deleteChatSessions(
            @RequestParam("chatId") String chatId,
            @RequestBody SessionManagementRequest.DeleteSessionsRequest request) {
        try {
            SessionManagementResponse response = sessionManagementClient.deleteChatSessions(chatId, request);
            if (response.isSuccess()) {
                List<String> sessionOutIds = request.getIds();
                if(CollectionUtil.isNotEmpty(sessionOutIds)){
                    ragUserChatAssistantSessionService.deleteByChatOutIdAndSessionOutIds(chatId, sessionOutIds);
                }
                return CommonResponse.success();
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("删除聊天助手会话失败", e);
            return CommonResponse.error("删除聊天助手会话失败：" + e.getMessage());
        }
    }

    /**
     * 聊天助手对话
     * @param chatId 聊天助手ID
     * @param request 对话请求
     * @return 对话响应
     */
    @SatPermission(apiDesc = "聊天助手对话", satellite = false)
    @PostMapping("/chats/completion")
    public CommonResponse<SessionManagementResponse.CompletionResponseData> chatCompletion(
            @RequestParam("chatId") String chatId,
            @RequestBody SessionManagementRequest.ConverseRequest request) {
        try {
            // 确保stream设置为false
            request.setStream(false);
            
            // 保存用户问题到文件
            saveMessageToFile(chatId, request.getSession_id(), "用户：" + request.getQuestion());
            
            // 调用API
            SessionManagementResponse response = sessionManagementClient.chatCompletion(chatId, request);
            
            if (response.isSuccess()) {
                // 获取并保存AI回答
                SessionManagementResponse.CompletionResponseData responseData = 
                    response.getData(SessionManagementResponse.CompletionResponseData.class);
                if (responseData != null && responseData.getAnswer() != null) {
                    saveMessageToFile(chatId, request.getSession_id(), "大模型：" + responseData.getAnswer() + "\n---------------------");
                }
                return CommonResponse.success(responseData);
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("聊天助手对话失败", e);
            return CommonResponse.error("聊天助手对话失败：" + e.getMessage());
        }
    }
    
    /**
     * 聊天助手对话（流式响应版本）
     * @param chatId 聊天助手ID
     * @param request 对话请求
     * @param response HTTP响应对象
     */
    @SatPermission(apiDesc = "聊天助手对话（流式）", satellite = false)
    @PostMapping("/chats/completionStream")
    public void chatCompletionStream(
            @RequestParam("chatId") String chatId,
            @RequestBody SessionManagementRequest.ConverseRequest request,
            HttpServletResponse response) {
        try {
            // 确保stream设置为true
            request.setStream(true);
            
            // 保存用户问题到文件
            saveMessageToFile(chatId, request.getSession_id(), "用户：" + request.getQuestion());
            
            // 设置响应头
            response.setContentType("text/event-stream");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("Connection", "keep-alive");
            
            PrintWriter writer = response.getWriter();
            
            // 调用流式API
            InputStream inputStream = sessionManagementClient.chatCompletionStream(chatId, request);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            
            // 用于累积完整的AI回复
            StringBuilder fullAiResponse = new StringBuilder();

            // 问答对话objMap
            Map<String, Object> fullAiResponseMap = null;

            String sessionId = request.getSession_id(); // 保存会话ID，可能在响应中获取新的

            String askQuestionId = null; // 保存当前问答聊天ID，在响应中获取新的
            
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data:")) {
                    String data = line.substring(5).trim(); // 去除"data:"前缀和可能的空格
                    
                    // 如果是空数据行，跳过处理
                    if (data.isEmpty()) {
                        continue;
                    }
                    
                    try {
                        // 解析JSON数据
                        Map<String, Object> responseMap = objectMapper.readValue(data, Map.class);
                        
                        // 检查响应代码
                        Integer code = (Integer) responseMap.get("code");
                        if (code != null && code == 0) { // 成功响应
                            Object dataObj = responseMap.get("data");
                            
                            // 检查是否是最后一条消息（data: { "code": 0, "data": true }）
                            if (dataObj instanceof Boolean && (Boolean) dataObj) {
                                // 结束流式响应
                                writer.write("data: " + data + "\n\n");
                                writer.flush();
                                break;
                            } 
                            // 正常的数据块
                            else if (dataObj instanceof Map) {
                                Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                                
                                // 提取回答内容
                                if (dataMap.containsKey("answer")) {
                                    String answerChunk = (String) dataMap.get("answer");
                                    if (answerChunk != null) {
                                        // 累积完整的AI回复
                                        fullAiResponse = new StringBuilder(answerChunk); // 使用完整内容，因为服务器每次都返回累积的回复
                                    }
                                }
                                
                                // 如果没有会话ID但响应中包含，则保存它
                                if (sessionId == null && dataMap.containsKey("session_id")) {
                                    sessionId = (String) dataMap.get("session_id");
                                }

                                // 如果没有前问答聊天ID但响应中包含，则保存它
                                if (askQuestionId == null && dataMap.containsKey("id")) {
                                    askQuestionId = (String) dataMap.get("id");
                                }

                                // 问答对话obj
                                fullAiResponseMap = dataMap;
                            }
                            
                            // 将数据发送给客户端
                            writer.write("data: " + data + "\n\n");
                            writer.flush();
                        } else {
                            // 错误响应
                            String message = (String) responseMap.getOrDefault("message", "Unknown error");
                            log.error("流式聊天助手对话错误: {}", message);
                            writer.write("data: " + data + "\n\n");
                            writer.flush();
                        }
                    } catch (Exception e) {
                        log.error("解析流式响应失败: {}", data, e);
                    }
                }
            }

            try {
                // 保存完整的AI回复到文件
                if (fullAiResponse.length() > 0 && sessionId != null) {
                    saveMessageToFile(chatId, sessionId, "大模型：" + fullAiResponse.toString() + "\n---------------------");
                }

                // 用于累积完整的AI JSON响应
                StringBuilder fullAiJsonResponse = new StringBuilder(JacksonUtil.toJsonString(fullAiResponseMap));
                if (fullAiJsonResponse.length() > 0) {
                    saveMessageJsonAsync(chatId, sessionId, askQuestionId, request.getQuestion(), fullAiJsonResponse.toString(), SpaceFusionStpUtil.getLoginId());
                }
            } catch (Exception e) {
                log.error("保存AI回复失败", e);
            }

            reader.close();
            inputStream.close();
            
        } catch (Exception e) {
            log.error("流式聊天助手对话失败", e);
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
     * 创建Agent会话
     * @param agentId Agent ID
     * @param request Agent会话请求
     * @return Agent会话响应
     */
    @SatPermission(apiDesc = "创建Agent会话", satellite = false)
    @PostMapping("/agents/createSession")
    public CommonResponse<SessionManagementResponse.AgentSessionResponseData> createAgentSession(
            @RequestParam("agentId") String agentId,
            @RequestBody SessionManagementRequest.AgentSessionRequest request) {
        try {
            SessionManagementResponse response = sessionManagementClient.createAgentSession(agentId, request);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getData(SessionManagementResponse.AgentSessionResponseData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("创建Agent会话失败", e);
            return CommonResponse.error("创建Agent会话失败：" + e.getMessage());
        }
    }

    /**
     * Agent对话
     * @param agentId Agent ID
     * @param request Agent对话请求
     * @return Agent对话响应
     */
    @SatPermission(apiDesc = "Agent对话", satellite = false)
    @PostMapping("/agents/completion")
    public CommonResponse<SessionManagementResponse.AgentCompletionResponseData> agentCompletion(
            @RequestParam("agentId") String agentId,
            @RequestBody SessionManagementRequest.AgentConverseRequest request) {
        try {
            SessionManagementResponse response = sessionManagementClient.agentCompletion(agentId, request);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getData(SessionManagementResponse.AgentCompletionResponseData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("Agent对话失败", e);
            return CommonResponse.error("Agent对话失败：" + e.getMessage());
        }
    }

    /**
     * 获取Agent会话列表
     * @param agentId Agent ID
     * @param page 页码
     * @param pageSize 每页数量
     * @param orderby 排序字段
     * @param desc 是否降序
     * @param id 会话ID筛选
     * @param userId 用户ID筛选
     * @param dsl 是否包含DSL
     * @return 会话列表响应
     */
    @SatPermission(apiDesc = "获取Agent会话列表", satellite = false)
    @PostMapping("/agents/listSessions")
    public CommonResponse<List<SessionManagementResponse.AgentSessionResponseData>> listAgentSessions(
            @RequestParam("agentId") String agentId,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(value = "orderby", required = false) String orderby,
            @RequestParam(value = "desc", required = false) Boolean desc,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "userId", required = false) String userId,
            @RequestParam(value = "dsl", required = false) Boolean dsl) {
        try {
            SessionManagementResponse response = sessionManagementClient.listAgentSessions(
                    agentId, page, pageSize, orderby, desc, id, userId, dsl);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getDataList(SessionManagementResponse.AgentSessionResponseData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("获取Agent会话列表失败", e);
            return CommonResponse.error("获取Agent会话列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取Agent会话列表（高级查询）
     * @param agentId Agent ID
     * @param queryParams 查询参数Map
     * @return 会话列表响应
     */
    @SatPermission(apiDesc = "获取Agent会话列表（高级查询）", satellite = false)
    @PostMapping("/agents/listSessionsAdvanced")
    public CommonResponse<List<SessionManagementResponse.AgentSessionResponseData>> listAgentSessionsAdvanced(
            @RequestParam("agentId") String agentId,
            @RequestBody(required = false) Map<String, Object> queryParams) {
        try {
            SessionManagementResponse response = sessionManagementClient.listAgentSessions(agentId, queryParams);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getDataList(SessionManagementResponse.AgentSessionResponseData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("获取Agent会话列表失败", e);
            return CommonResponse.error("获取Agent会话列表失败：" + e.getMessage());
        }
    }

    /**
     * 删除Agent会话
     * @param agentId Agent ID
     * @param request 删除会话请求
     * @return 删除会话响应
     */
    @SatPermission(apiDesc = "删除Agent会话", satellite = false)
    @PostMapping("/agents/deleteSessions")
    public CommonResponse<?> deleteAgentSessions(
            @RequestParam("agentId") String agentId,
            @RequestBody SessionManagementRequest.DeleteSessionsRequest request) {
        try {
            SessionManagementResponse response = sessionManagementClient.deleteAgentSessions(agentId, request);
            if (response.isSuccess()) {
                return CommonResponse.success();
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("删除Agent会话失败", e);
            return CommonResponse.error("删除Agent会话失败：" + e.getMessage());
        }
    }

    /**
     * 获取相关问题
     * @param request 相关问题请求
     * @return 相关问题响应
     */
    @SatPermission(apiDesc = "获取相关问题", satellite = false)
    @PostMapping("/relatedQuestions")
    public CommonResponse<SessionManagementResponse.RelatedQuestionsData> getRelatedQuestions(
            @RequestBody SessionManagementRequest.RelatedQuestionsRequest request) {
        try {
            SessionManagementResponse response = sessionManagementClient.getRelatedQuestions(request);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getData(SessionManagementResponse.RelatedQuestionsData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("获取相关问题失败", e);
            return CommonResponse.error("获取相关问题失败：" + e.getMessage());
        }
    }

    /**
     * 保存消息到文件
     * @param chatId 聊天助手ID
     * @param sessionId 会话ID
     * @param message 消息内容
     */
    private void saveMessageToFile(String chatId, String sessionId, String message) {
        if (sessionId == null) {
            // 如果sessionId为空，暂不保存
            return;
        }
        
        executor.submit(() -> {
            try {
                // 确保目录存在
                Path directoryPath = Paths.get(CHAT_DATA_DIR);
                if (!Files.exists(directoryPath)) {
                    Files.createDirectories(directoryPath);
                }
                
                // 构建文件路径: chatId,sessionId.txt
                Path filePath = directoryPath.resolve(chatId + "," + sessionId + ".txt");
                
                // 追加模式写入文件
                Files.write(
                    filePath, 
                    (message + System.lineSeparator() + System.lineSeparator()).getBytes(),
                    Files.exists(filePath) ? StandardOpenOption.APPEND : StandardOpenOption.CREATE
                );
                
            } catch (Exception e) {
                log.error("保存聊天记录失败: chatId={}, sessionId={}", chatId, sessionId, e);
            }
        });
    }

    /**
     * 保存消息到数据库表（异步）
     * @param chatId 聊天助手ID
     * @param sessionId 会话ID
     * @param messageJson 消息内容json
     */
    private void saveMessageJsonAsync(String chatId, String sessionId, String askQuestionOutId, String questionContent, String messageJson, Long loginId) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            saveMessageJsonSync(chatId, sessionId, askQuestionOutId, questionContent, messageJson, loginId);
        });
    }

    /**
     * 保存消息到数据库表（同步）
     * @param chatId 聊天助手ID
     * @param sessionId 会话ID
     * @param messageJson 消息内容json
     */
    private void saveMessageJsonSync(String chatId, String sessionId, String askQuestionOutId, String questionContent, String messageJson, Long loginId) {
        BRagUserChatAssistantSessionHistory ragUserChatAssistantSessionHistory = new BRagUserChatAssistantSessionHistory();
        ragUserChatAssistantSessionHistory.setChatOutId(chatId);
        ragUserChatAssistantSessionHistory.setSessionOutId(sessionId);
        ragUserChatAssistantSessionHistory.setAskQuestionOutId(askQuestionOutId);
        ragUserChatAssistantSessionHistory.setQuestionContent(questionContent);
        ragUserChatAssistantSessionHistory.setAnswerJson(messageJson);
        ragUserChatAssistantSessionHistory.setCreateUserId(loginId);
        ragUserChatAssistantSessionHistory.setCreateTime(LocalDateTime.now());
        ragUserChatAssistantSessionHistoryService.save(ragUserChatAssistantSessionHistory);
    }
} 