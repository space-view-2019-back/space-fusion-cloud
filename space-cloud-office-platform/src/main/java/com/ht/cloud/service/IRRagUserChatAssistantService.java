package com.ht.cloud.service;

import com.ht.cloud.model.entity.RRagUserChatAssistant;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementRequest;
import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-05-13
 */
public interface IRRagUserChatAssistantService extends IService<RRagUserChatAssistant> {

    /**
     * 创建聊天助手
     * @param name 聊天助手名称
     * @param datasetOutIds 关联的数据集外部ID列表
     * @param userId 用户ID
     * @return 创建结果
     */
    CommonResponse<?> createChatAssistant(String name, List<String> datasetOutIds, Long userId);
    
    /**
     * 创建聊天助手（高级版本）
     * @param request 创建聊天助手请求
     * @param userId 用户ID
     * @return 创建结果
     */
    CommonResponse<?> createChatAssistant(ChatAssistantManagementRequest.CreateChatAssistantRequest request, Long userId);
    
    /**
     * 更新聊天助手关联的知识库
     * @param chatOutId 聊天助手外部ID
     * @param datasetOutIds 新的数据集外部ID列表
     * @param userId 用户ID
     * @return 更新结果
     */
    CommonResponse<?> updateChatAssistantDatasets(String chatOutId, List<String> datasetOutIds, Long userId);
}
