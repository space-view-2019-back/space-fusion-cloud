package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.*;
import com.ht.cloud.forest.ragflow.model.DatasetManagementRequest;
import com.ht.cloud.forest.ragflow.model.DatasetManagementResponse;

/**
 * @program: space-fusion-cloud
 * @description: 管理RagFlow数据集
 * @author: Jason
 * @create: 2025-05-06
 */
@BaseRequest(
    baseURL = "${ragFlowBaseUrl}",
    headers = {
        "Content-Type: application/json",
        "Authorization: Bearer ${ragFlowApiKey}"
    }
)
public interface DatasetManagementClient {
    
    /**
     * 创建数据集
     * @param request 创建数据集请求体
     * @return 创建数据集响应
     */
    @Post("/api/v1/datasets")
    DatasetManagementResponse createDataset(@JSONBody DatasetManagementRequest.CreateDatasetRequest request);
}


