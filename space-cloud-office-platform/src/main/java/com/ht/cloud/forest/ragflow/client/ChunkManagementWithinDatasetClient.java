package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.ht.cloud.forest.ragflow.model.ChunkRetrievalRequest;
import com.ht.cloud.forest.ragflow.model.ChunkRetrievalResponse;

/**
 * @description: 管理RagFlow数据集中的Chunk客户端
 */
@BaseRequest(
    baseURL = "${ragFlowBaseUrl}",
    headers = {
        "Content-Type: application/json",
        "Authorization: Bearer ${ragFlowApiKey}"
    }
)
public interface ChunkManagementWithinDatasetClient {

    /**
     * 检索数据块
     * 
     * 使用示例:
     * ChunkRetrievalRequest request = ChunkRetrievalRequest.builder()
     *     .question("What is advantage of ragflow?")
     *     .dataset_ids(Arrays.asList("datasetId1"))
     *     .build();
     * ChunkRetrievalResponse response = client.retrieveChunks(request);
     * 
     * @param request 检索数据块请求
     * @return 检索数据块响应
     */
    @Post("/api/v1/retrieval")
    ChunkRetrievalResponse retrieveChunks(@JSONBody ChunkRetrievalRequest request);
} 