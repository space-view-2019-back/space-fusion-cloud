package com.ht.cloud.service;

import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementResponse;
import com.ht.cloud.model.dto.rag.UpdateRagChatAssistantDatasetDTO;
import com.ht.cloud.model.entity.RRagUserChatAssistant;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementRequest;
import java.util.List;
import java.util.Map;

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
     * @return 更新结果
     */
    CommonResponse<?> updateChatAssistantDatasets(UpdateRagChatAssistantDatasetDTO updateRagChatAssistantDatasetDTO);
    
    /**
     * 获取聊天助手列表
     * @param queryParams 查询参数Map，支持 page, page_size, orderby, desc, id, name 等参数
     * @return 聊天助手列表
     */
    CommonResponse<List<ChatAssistantManagementResponse.ListChatAssistantsResponseData>> listChatAssistants(Map<String, Object> queryParams);

    CommonResponse<?> updateAllAssistantsModel();
}
