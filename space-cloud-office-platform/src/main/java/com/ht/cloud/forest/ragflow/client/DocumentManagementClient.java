package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.DataFile;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Put;
import com.dtflys.forest.annotation.Var;
import com.ht.cloud.forest.ragflow.model.DocumentManagementRequest;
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

    /**
     * 解析文档
     * @param datasetId 数据集ID（路径参数）
     * @param request 解析文档请求体（JSON格式）
     * @return 基础响应
     */
    @Post(
        url = "/api/v1/datasets/{datasetId}/chunks",
        headers = "Content-Type: application/json"
    )
    DocumentManagementResponse parseDocuments(
        @Var("datasetId") String datasetId,
        @JSONBody DocumentManagementRequest.ParseDocumentRequest request
    );
    
    /**
     * 更新文档
     * @param datasetId 数据集ID（路径参数）
     * @param documentId 文档ID（路径参数）
     * @param request 更新文档请求体（JSON格式）
     * @return 基础响应
     */
    @Put(
        url = "/api/v1/datasets/{datasetId}/documents/{documentId}",
        headers = "Content-Type: application/json"
    )
    DocumentManagementResponse updateDocument(
        @Var("datasetId") String datasetId,
        @Var("documentId") String documentId,
        @JSONBody DocumentManagementRequest.UpdateDocumentRequest request
    );
}