package com.ht.cloud.controller;

import com.ht.cloud.forest.ragflow.client.SessionManagementClient;
import com.ht.cloud.forest.ragflow.model.SessionManagementRequest;
import com.ht.cloud.forest.ragflow.model.SessionManagementResponse;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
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
import java.util.List;
import java.util.Map;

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
    private SessionManagementClient sessionManagementClient;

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
            SessionManagementResponse response = sessionManagementClient.createChatSession(chatId, request);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getData(SessionManagementResponse.SessionCreateResponseData.class));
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
            SessionManagementResponse response = sessionManagementClient.chatCompletion(chatId, request);
            if (response.isSuccess()) {
                return CommonResponse.success(response.getData(SessionManagementResponse.CompletionResponseData.class));
            } else {
                return CommonResponse.error(response.getMessage());
            }
        } catch (Exception e) {
            log.error("聊天助手对话失败", e);
            return CommonResponse.error("聊天助手对话失败：" + e.getMessage());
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
} 