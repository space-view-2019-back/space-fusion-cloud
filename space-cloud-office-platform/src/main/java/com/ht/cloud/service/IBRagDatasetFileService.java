package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.vo.rag.BRagDatasetFilePageVo;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 知识库主表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
public interface IBRagDatasetFileService extends IService<BRagDatasetFile> {

    /**
     * 上传单个文件（流式上传）
     * @param datasetOutId 数据集外部ID
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFile(String datasetOutId, MultipartFile file, Long createUserId);
    
    /**
     * 上传单个文件（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFileWithProgress(String datasetOutId, MultipartFile file, Long createUserId);
    
    /**
     * 上传多个文件（每个文件单独请求）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应列表
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFiles(String datasetOutId, MultipartFile[] files, Long createUserId);
    
    /**
     * 批量上传多个文件（单个请求）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesBatch(String datasetOutId, MultipartFile[] files, Long createUserId);
    
    /**
     * 批量上传多个文件（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesBatchWithProgress(String datasetOutId, MultipartFile[] files, Long createUserId);
    
    /**
     * 使用传统方式上传多个文件（使用临时文件）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesLegacy(String datasetOutId, MultipartFile[] files, Long createUserId);

    /**
     * 解析文档（支持多文件）
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 解析响应
     */
    CommonResponse<?> parseDocuments(String datasetOutId, List<String> fileOutIds, Long userId);
    
    /**
     * 解析单个文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 解析响应
     */
    CommonResponse<?> parseDocument(String datasetOutId, String fileOutId, Long userId);

    /**
     * 停止解析文档（支持多文件）
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 停止解析响应
     */
    CommonResponse<?> stopParseDocuments(String datasetOutId, List<String> fileOutIds, Long userId);
    
    /**
     * 停止解析单个文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 停止解析响应
     */
    CommonResponse<?> stopParseDocument(String datasetOutId, String fileOutId, Long userId);

    /**
     * 删除文档（支持多文件）
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 删除响应
     */
    CommonResponse<?> deleteDocuments(String datasetOutId, List<String> fileOutIds, Long userId);
    
    /**
     * 删除单个文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 删除响应
     */
    CommonResponse<?> deleteDocument(String datasetOutId, String fileOutId, Long userId);

    /**
     * 获取文档列表
     * @param datasetOutId 数据集外部ID
     * @param keywords 搜索关键词
     * @param page 当前页码
     * @param pageSize 每页大小
     * @param queryParams 其他查询参数
     * @return 文档列表
     */
    CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(String datasetOutId, String keywords, Integer page, Integer pageSize, Map<String, Object> queryParams);
    
    /**
     * 获取文档列表（简化版）
     * @param datasetOutId 数据集外部ID
     * @param queryParams 查询参数
     * @return 文档列表
     */
    CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(String datasetOutId, Map<String, Object> queryParams);

    /**
     * 使用Map方式批量上传文件
     * @param datasetOutId 数据集外部ID
     * @param fileMap 文件Map，键为文件名，值为文件内容字节数组
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFilesByMap(String datasetOutId, Map<String, byte[]> fileMap, Long createUserId);
    
    /**
     * 使用Map方式批量上传文件（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param fileMap 文件Map，键为文件名，值为文件内容字节数组
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFilesByMapWithProgress(String datasetOutId, Map<String, byte[]> fileMap, Long createUserId);
    
    /**
     * 使用Map方式批量上传输入流
     * @param datasetOutId 数据集外部ID
     * @param streamMap 输入流Map，键为文件名，值为文件输入流
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadStreamsByMap(String datasetOutId, Map<String, InputStream> streamMap, Long createUserId);
    
    /**
     * 使用Map方式批量上传输入流（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param streamMap 输入流Map，键为文件名，值为文件输入流
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadStreamsByMapWithProgress(String datasetOutId, Map<String, InputStream> streamMap, Long createUserId);

    /**
     * 上传一个默认的文本文件（名为"默认文件.txt"）
     * 仅需要传入数据集外部ID，内部会自动创建并上传文件
     *
     * @param datasetOutId 数据集外部ID
     * @return 上传响应
     */
    CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadDefaultTextFile(String datasetOutId);
    
    /**
     * 获取本地文档列表并与远程数据合并
     * @param datasetOutId 数据集外部ID
     * @param keywords 关键词搜索
     * @param page 页码
     * @param pageSize 每页大小
     * @return 文档列表（本地+远程合并数据）
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<BRagDatasetFilePageVo> localListDocuments(String datasetOutId, String keywords, Integer page, Integer pageSize);
    
    /**
     * 下载文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @return 文件字节数组
     */
    byte[] downloadDocument(String datasetOutId, String fileOutId);


    /**
     * 根据文件外部文件ID获取数据集外部ID
     * @param fileOutId
     * @return
     */
    CommonResponse<String> getDatasetOutIdByFileOutId(String fileOutId);
    
    /**
     * 更新文档名称
     * @param datasetOutId 知识库外部ID
     * @param fileOutId 文件外部ID
     * @param name 新的文件名称
     * @return 更新结果
     */
    CommonResponse<?> updateDocumentName(String datasetOutId, String fileOutId, String name);
}
