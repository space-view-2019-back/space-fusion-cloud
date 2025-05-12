package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.DataFile;
import com.dtflys.forest.annotation.Get;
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
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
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
    
    /**
     * 下载文档
     * 直接返回文件的二进制内容，调用方需自行处理文件保存逻辑
     * 使用示例:
     * byte[] fileData = client.downloadDocument("datasetId", "documentId");
     * Files.write(Paths.get("/path/to/save/file.docx"), fileData);
     * 
     * @param datasetId 数据集ID（路径参数）
     * @param documentId 文档ID（路径参数）
     * @return 下载的文件内容（二进制）
     */
    @Get(
        url = "/api/v1/datasets/{datasetId}/documents/{documentId}",
        headers = {
            "Content-Type: application/octet-stream"
        }
    )
    byte[] downloadDocument(
        @Var("datasetId") String datasetId,
        @Var("documentId") String documentId
    );
}