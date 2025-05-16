package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.*;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementRequest;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementResponse;

import java.util.Map;

/**
 * @description: 管理RagFlow聊天助手
 */
@BaseRequest(
    baseURL = "${ragFlowBaseUrl}",
    headers = {
        "Content-Type: application/json",
        "Authorization: Bearer ${ragFlowApiKey}"
    }
)
public interface ChatAssistantManagementClient {

    /**
     * 创建聊天助手
     * 
     * 使用示例:
     * ChatAssistantManagementRequest.CreateChatAssistantRequest request = new ChatAssistantManagementRequest.CreateChatAssistantRequest();
     * request.setName("测试助手");
     * request.setDataset_ids(Arrays.asList("datasetId1", "datasetId2"));
     * ChatAssistantManagementResponse response = client.createChatAssistant(request);
     * 
     * @param request 创建聊天助手请求体
     * @return 创建聊天助手响应
     */
    @Post("/api/v1/chats")
    ChatAssistantManagementResponse createChatAssistant(@JSONBody ChatAssistantManagementRequest.CreateChatAssistantRequest request);
    
    /**
     * 更新聊天助手
     * 
     * 使用示例:
     * ChatAssistantManagementRequest.UpdateChatAssistantRequest request = new ChatAssistantManagementRequest.UpdateChatAssistantRequest();
     * request.setName("更新后的助手名称");
     * request.setDataset_ids(Arrays.asList("datasetId1", "datasetId3"));
     * ChatAssistantManagementResponse response = client.updateChatAssistant("chatId", request);
     * 
     * @param chatId 聊天助手ID
     * @param request 更新聊天助手请求体
     * @return 基础响应
     */
    @Put("/api/v1/chats/{chat_id}")
    ChatAssistantManagementResponse updateChatAssistant(
        @Var("chat_id") String chatId,
        @JSONBody ChatAssistantManagementRequest.UpdateChatAssistantRequest request
    );
    
    /**
     * 删除聊天助手
     * 
     * 使用示例:
     * ChatAssistantManagementRequest.DeleteChatAssistantsRequest request = new ChatAssistantManagementRequest.DeleteChatAssistantsRequest();
     * List<String> ids = Arrays.asList("chatId1", "chatId2");
     * request.setIds(ids);
     * ChatAssistantManagementResponse response = client.deleteChatAssistants(request);
     * 
     * @param request 删除聊天助手请求体，包含要删除的聊天助手ID列表
     * @return 基础响应
     */
    @Delete("/api/v1/chats")
    ChatAssistantManagementResponse deleteChatAssistants(@JSONBody ChatAssistantManagementRequest.DeleteChatAssistantsRequest request);
    
    /**
     * 查询聊天助手列表（带所有可选参数）
     * 
     * @param page 页码，默认为1（可选）
     * @param pageSize 每页数量，默认为30（可选）
     * @param orderby 排序字段，可选值：create_time(默认)、update_time（可选）
     * @param desc 是否降序排序，默认为true（可选）
     * @param id 聊天助手ID筛选（可选）
     * @param name 聊天助手名称筛选（可选）
     * @return 聊天助手列表响应
     */
    @Get("/api/v1/chats")
    ChatAssistantManagementResponse listChatAssistants(
        @Query("page") Integer page,
        @Query("page_size") Integer pageSize,
        @Query("orderby") String orderby,
        @Query("desc") Boolean desc,
        @Query("id") String id,
        @Query("name") String name
    );
    
    /**
     * 简化版查询聊天助手列表（使用Map传递可选参数）
     * 可用参数:
     * - page: 页码，默认为1
     * - page_size: 每页数量，默认为30
     * - orderby: 排序字段，可选值：create_time(默认)、update_time
     * - desc: 是否降序排序，默认为true
     * - id: 聊天助手ID筛选
     * - name: 聊天助手名称筛选
     * 
     * 使用示例:
     * Map<String, Object> params = new HashMap<>();
     * params.put("page", 1);
     * params.put("page_size", 10);
     * ChatAssistantManagementResponse response = client.listChatAssistants(params);
     * 
     * @param queryParams 查询参数Map
     * @return 聊天助手列表响应
     */
    @Get("/api/v1/chats")
    ChatAssistantManagementResponse listChatAssistants(@Query Map<String, Object> queryParams);
} 