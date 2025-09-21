package com.ht.cloud.forest.ragflow.client;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.DataFile;
import com.dtflys.forest.annotation.Delete;
import com.dtflys.forest.annotation.Get;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;
import com.dtflys.forest.annotation.Put;
import com.dtflys.forest.annotation.Query;
import com.dtflys.forest.annotation.Var;
import com.dtflys.forest.callback.OnProgress;
import com.ht.cloud.forest.ragflow.model.DocumentManagementRequest;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;

import java.io.File;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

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
     * 上传单个文档（基本方法）
     * @param datasetId 数据集ID
     * @param file 上传文件（使用@DataFile注解标记表单字段）
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadDocument(
        @Var("datasetId") String datasetId,
        @DataFile("file") File file
    );
    
    /**
     * 上传单个文档（保留原始文件名）
     * @param datasetId 数据集ID
     * @param file 上传文件（使用@DataFile注解标记表单字段）
     * @param fileName 文件名（可选，不传时使用file对象原始文件名）
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadDocument(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${filename}") File file,
        @Var("filename") String fileName
    );
    
    /**
     * 上传单个文档（带进度监听）
     * @param datasetId 数据集ID
     * @param file 上传文件
     * @param onProgress 上传进度监听回调
     * @return 上传文档响应
     * 
     * 使用示例:
     * File file = new File("path/to/file.txt");
     * client.uploadDocument("datasetId", file, progress -> {
     *     System.out.println("上传进度: " + Math.round(progress.getRate() * 100) + "%");
     * });
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadDocument(
        @Var("datasetId") String datasetId,
        @DataFile("file") File file,
        OnProgress onProgress
    );
    
    /**
     * 上传单个文档（保留文件名 + 进度监听）
     * @param datasetId 数据集ID
     * @param file 上传文件
     * @param fileName 自定义文件名
     * @param onProgress 上传进度监听回调
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadDocument(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${filename}") File file,
        @Var("filename") String fileName,
        OnProgress onProgress
    );
    
    /**
     * 上传多个文档
     * @param datasetId 数据集ID
     * @param files 多个上传文件
     * @return 上传文档响应
     * 
     * 使用示例:
     * List<File> files = new ArrayList<>();
     * files.add(new File("path/to/file1.txt"));
     * files.add(new File("path/to/file2.pdf"));
     * DocumentManagementResponse response = client.uploadDocuments("datasetId", files);
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data",
            readTimeout = 3600000,
            connectTimeout = 3600000)
    DocumentManagementResponse uploadDocuments(
        @Var("datasetId") String datasetId,
        @DataFile("file") List<File> files
    );
    
    /**
     * 上传多个文档（带进度监听）
     * @param datasetId 数据集ID
     * @param files 多个上传文件
     * @param onProgress 上传进度监听回调
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadDocuments(
        @Var("datasetId") String datasetId,
        @DataFile("file") List<File> files,
        OnProgress onProgress
    );
    
    /**
     * 上传文件路径字符串
     * @param datasetId 数据集ID
     * @param filePath 文件路径字符串
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadPath(
        @Var("datasetId") String datasetId,
        @DataFile("file") String filePath
    );
    
    /**
     * 上传字节数组
     * @param datasetId 数据集ID
     * @param fileBytes 文件字节数组
     * @param fileName 文件名
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadBytes(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${filename}") byte[] fileBytes,
        @Var("filename") String fileName
    );
    
    /**
     * 上传输入流
     * @param datasetId 数据集ID
     * @param inputStream 文件输入流
     * @param fileName 文件名
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadInputStream(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${filename}") InputStream inputStream,
        @Var("filename") String fileName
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
    
    /**
     * 查询数据集下的文档列表（带所有可选参数）
     * @param datasetId 数据集ID（路径参数）
     * @param keywords 关键词，用于匹配文档标题（可选）
     * @param page 页码，默认为1（可选）
     * @param pageSize 每页数量，默认为30（可选）
     * @param orderby 排序字段，可选值：create_time(默认)、update_time（可选）
     * @param desc 是否降序排序，默认为true（可选）
     * @param id 文档ID筛选（可选）
     * @param name 文档名称筛选（可选）
     * @return 文档列表响应
     */
    @Get(
        url = "/api/v1/datasets/{datasetId}/documents",
        headers = "Content-Type: application/json"
    )
    DocumentManagementResponse listDocuments(
        @Var("datasetId") String datasetId,
        @Query("keywords") String keywords,
        @Query("page") Integer page,
        @Query("page_size") Integer pageSize,
        @Query("orderby") String orderby,
        @Query("desc") Boolean desc,
        @Query("id") String id,
        @Query("name") String name
    );
    
    /**
     * 简化版查询数据集下的文档列表（使用Map传递可选参数）
     * 可用参数:
     * - keywords: 关键词，用于匹配文档标题
     * - page: 页码，默认为1
     * - page_size: 每页数量，默认为30
     * - orderby: 排序字段，可选值：create_time(默认)、update_time
     * - desc: 是否降序排序，默认为true
     * - id: 文档ID筛选
     * - name: 文档名称筛选
     * 
     * 使用示例:
     * Map<String, Object> params = new HashMap<>();
     * params.put("page", 1);
     * params.put("page_size", 10);
     * DocumentManagementResponse response = client.listDocuments("datasetId", params);
     * List<DocumentInfo> docs = response.getDataList(ListDocumentsResponseData.class).getDocs();
     * 
     * @param datasetId 数据集ID（路径参数）
     * @param queryParams 查询参数Map
     * @return 文档列表响应
     */
    @Get(
        url = "/api/v1/datasets/{datasetId}/documents",
        headers = "Content-Type: application/json"
    )
    DocumentManagementResponse listDocuments(
        @Var("datasetId") String datasetId,
        @Query Map<String, Object> queryParams
    );
    
    /**
     * 删除文档
     * 
     * 使用示例:
     * DocumentManagementRequest.DeleteDocumentsRequest request = new DocumentManagementRequest.DeleteDocumentsRequest();
     * List<String> ids = Arrays.asList("id1", "id2");
     * request.setIds(ids);
     * DocumentManagementResponse response = client.deleteDocuments("datasetId", request);
     * 
     * @param datasetId 数据集ID（路径参数）
     * @param request 删除文档请求体，包含要删除的文档ID列表
     * @return 基础响应
     */
    @Delete(
        url = "/api/v1/datasets/{datasetId}/documents",
        headers = "Content-Type: application/json"
    )
    DocumentManagementResponse deleteDocuments(
        @Var("datasetId") String datasetId,
        @JSONBody DocumentManagementRequest.DeleteDocumentsRequest request
    );
    
    /**
     * 停止解析文档
     * 
     * 使用示例:
     * DocumentManagementRequest.StopParsingDocumentsRequest request = new DocumentManagementRequest.StopParsingDocumentsRequest();
     * List<String> documentIds = Arrays.asList("id1", "id2");
     * request.setDocument_ids(documentIds);
     * DocumentManagementResponse response = client.stopParsingDocuments("datasetId", request);
     * 
     * @param datasetId 数据集ID（路径参数）
     * @param request 停止解析文档请求体，包含要停止解析的文档ID列表
     * @return 基础响应
     */
    @Delete(
        url = "/api/v1/datasets/{datasetId}/chunks",
        headers = "Content-Type: application/json"
    )
    DocumentManagementResponse stopParsingDocuments(
        @Var("datasetId") String datasetId,
        @JSONBody DocumentManagementRequest.StopParsingDocumentsRequest request
    );

    /**
     * 上传多个输入流（单个请求中同时上传多个文件）
     * @param datasetId 数据集ID
     * @param inputStreams 多个文件输入流列表
     * @param fileNames 对应的文件名列表
     * @return 上传文档响应
     * 
     * 注意：inputStreams和fileNames的长度必须一致，且一一对应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadInputStreams(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${_fileName}") List<InputStream> inputStreams,
        @Var("_fileName") List<String> fileNames
    );
    
    /**
     * 上传多个输入流（带进度监听）
     * @param datasetId 数据集ID
     * @param inputStreams 多个文件输入流列表
     * @param fileNames 对应的文件名列表
     * @param onProgress 上传进度监听回调
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadInputStreams(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${_fileName}") List<InputStream> inputStreams,
        @Var("_fileName") List<String> fileNames,
        OnProgress onProgress
    );

    /**
     * 上传Map包装的文件列表（byte[]数组版本）
     * 其中 ${_key} 代表Map中每一次迭代中的键值，将作为文件名
     * 
     * @param datasetId 数据集ID
     * @param byteArrayMap 文件字节数组Map，键为文件名，值为文件内容
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadByteArrayMap(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${_key}") Map<String, byte[]> byteArrayMap
    );
    
    /**
     * 上传Map包装的文件列表（byte[]数组版本 + 进度监听）
     * 其中 ${_key} 代表Map中每一次迭代中的键值，将作为文件名
     * 
     * @param datasetId 数据集ID
     * @param byteArrayMap 文件字节数组Map，键为文件名，值为文件内容
     * @param onProgress 上传进度监听回调
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadByteArrayMap(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${_key}") Map<String, byte[]> byteArrayMap,
        OnProgress onProgress
    );
    
    /**
     * 上传Map包装的文件列表（InputStream流版本）
     * 其中 ${_key} 代表Map中每一次迭代中的键值，将作为文件名
     * 
     * @param datasetId 数据集ID
     * @param inputStreamMap 文件输入流Map，键为文件名，值为文件输入流
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadInputStreamMap(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${_key}") Map<String, InputStream> inputStreamMap
    );
    
    /**
     * 上传Map包装的文件列表（InputStream流版本 + 进度监听）
     * 其中 ${_key} 代表Map中每一次迭代中的键值，将作为文件名
     * 
     * @param datasetId 数据集ID
     * @param inputStreamMap 文件输入流Map，键为文件名，值为文件输入流
     * @param onProgress 上传进度监听回调
     * @return 上传文档响应
     */
    @Post(url = "/api/v1/datasets/{datasetId}/documents",
            headers = "Content-Type: multipart/form-data")
    DocumentManagementResponse uploadInputStreamMap(
        @Var("datasetId") String datasetId,
        @DataFile(value = "file", fileName = "${_key}") Map<String, InputStream> inputStreamMap,
        OnProgress onProgress
    );
}