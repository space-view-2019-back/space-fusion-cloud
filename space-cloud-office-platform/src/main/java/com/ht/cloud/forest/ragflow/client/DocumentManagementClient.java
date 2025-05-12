package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.DataFile;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Var;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;

import java.io.File;

/**
 * @program: space-fusion-cloud
 * @description: 管理RagFlow文档
 * @author: chenpeihua
 * @create: 2025-05-12
 */
@BaseRequest(
    baseURL = "${ragFlowBaseUrl}",
    headers = {
        "Content-Type: multipart/form-data",
        "Authorization: Bearer ${ragFlowApiKey}"
    }
)
public interface DocumentManagementClient {

    /**
     * 上传文档
     * @param datasetId 数据集ID
     * @param file 上传文件（使用@Part注解标记表单字段）
     * @return 上传文档响应
     */
    @Post("/api/v1/datasets/{datasetId}/documents")
    DocumentManagementResponse uploadDocument(
        @Var("datasetId") String datasetId,
        @DataFile("file") File file
    );
}