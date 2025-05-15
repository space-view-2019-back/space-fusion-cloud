package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.Delete;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Put;
import com.dtflys.forest.annotation.Query;
import com.dtflys.forest.annotation.Var;
import com.ht.cloud.forest.ragflow.model.SessionManagementRequest;
import com.ht.cloud.forest.ragflow.model.SessionManagementResponse;

import java.io.InputStream;
import java.util.Map;

/**
 * @program: space-fusion-cloud
 * @description: 管理RagFlow会话
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@BaseRequest(
    baseURL = "${ragFlowBaseUrl}",
    headers = {
        "Authorization: Bearer ${ragFlowApiKey}"
    }
)
public interface SessionManagementClient {

    /**
     * 创建聊天助手会话
     * @param chatId 聊天助手ID
     * @param request 创建会话请求
     * @return 创建会话响应
     */
    @Post(
        url = "/api/v1/chats/{chatId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse createChatSession(
        @Var("chatId") String chatId,
        @JSONBody SessionManagementRequest.CreateSessionRequest request
    );
    
    /**
     * 更新聊天助手会话
     * @param chatId 聊天助手ID
     * @param sessionId 会话ID
     * @param request 更新会话请求
     * @return 更新会话响应
     */
    @Put(
        url = "/api/v1/chats/{chatId}/sessions/{sessionId}",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse updateChatSession(
        @Var("chatId") String chatId,
        @Var("sessionId") String sessionId,
        @JSONBody SessionManagementRequest.UpdateSessionRequest request
    );
    
    /**
     * 获取聊天助手会话列表（完整参数版）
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
    @Get(
        url = "/api/v1/chats/{chatId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse listChatSessions(
        @Var("chatId") String chatId,
        @Query("page") Integer page,
        @Query("page_size") Integer pageSize,
        @Query("orderby") String orderby,
        @Query("desc") Boolean desc,
        @Query("name") String name,
        @Query("id") String id,
        @Query("user_id") String userId
    );
    
    /**
     * 获取聊天助手会话列表（Map参数版）
     * @param chatId 聊天助手ID
     * @param queryParams 查询参数Map
     * @return 会话列表响应
     */
    @Get(
        url = "/api/v1/chats/{chatId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse listChatSessions(
        @Var("chatId") String chatId,
        @Query Map<String, Object> queryParams
    );
    
    /**
     * 删除聊天助手会话
     * @param chatId 聊天助手ID
     * @param request 删除会话请求
     * @return 删除会话响应
     */
    @Delete(
        url = "/api/v1/chats/{chatId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse deleteChatSessions(
        @Var("chatId") String chatId,
        @JSONBody SessionManagementRequest.DeleteSessionsRequest request
    );
    
    /**
     * 聊天助手对话
     * @param chatId 聊天助手ID
     * @param request 对话请求
     * @return 对话响应
     */
    @Post(
        url = "/api/v1/chats/{chatId}/completions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse chatCompletion(
        @Var("chatId") String chatId,
        @JSONBody SessionManagementRequest.ConverseRequest request
    );
    
    /**
     * 聊天助手对话流式响应版本
     * @param chatId 聊天助手ID
     * @param request 对话请求（stream字段应设置为true）
     * @return 原始输入流响应
     */
    @Post(
        url = "/api/v1/chats/{chatId}/completions",
        headers = "Content-Type: application/json",
            readTimeout = 180000
    )
    InputStream chatCompletionStream(
        @Var("chatId") String chatId,
        @JSONBody SessionManagementRequest.ConverseRequest request
    );
    
    /**
     * 创建Agent会话
     * @param agentId Agent ID
     * @param request Agent会话请求
     * @return Agent会话响应
     */
    @Post(
        url = "/api/v1/agents/{agentId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse createAgentSession(
        @Var("agentId") String agentId,
        @JSONBody SessionManagementRequest.AgentSessionRequest request
    );
    
    /**
     * Agent对话
     * @param agentId Agent ID
     * @param request Agent对话请求
     * @return Agent对话响应
     */
    @Post(
        url = "/api/v1/agents/{agentId}/completions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse agentCompletion(
        @Var("agentId") String agentId,
        @JSONBody SessionManagementRequest.AgentConverseRequest request
    );
    
    /**
     * 获取Agent会话列表（完整参数版）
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
    @Get(
        url = "/api/v1/agents/{agentId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse listAgentSessions(
        @Var("agentId") String agentId,
        @Query("page") Integer page,
        @Query("page_size") Integer pageSize,
        @Query("orderby") String orderby,
        @Query("desc") Boolean desc,
        @Query("id") String id,
        @Query("user_id") String userId,
        @Query("dsl") Boolean dsl
    );
    
    /**
     * 获取Agent会话列表（Map参数版）
     * @param agentId Agent ID
     * @param queryParams 查询参数Map
     * @return 会话列表响应
     */
    @Get(
        url = "/api/v1/agents/{agentId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse listAgentSessions(
        @Var("agentId") String agentId,
        @Query Map<String, Object> queryParams
    );
    
    /**
     * 删除Agent会话
     * @param agentId Agent ID
     * @param request 删除会话请求
     * @return 删除会话响应
     */
    @Delete(
        url = "/api/v1/agents/{agentId}/sessions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse deleteAgentSessions(
        @Var("agentId") String agentId,
        @JSONBody SessionManagementRequest.DeleteSessionsRequest request
    );
    
    /**
     * 获取相关问题
     * @param request 相关问题请求
     * @return 相关问题响应
     */
    @Post(
        url = "/v1/conversation/related_questions",
        headers = "Content-Type: application/json"
    )
    SessionManagementResponse getRelatedQuestions(
        @JSONBody SessionManagementRequest.RelatedQuestionsRequest request
    );
} 