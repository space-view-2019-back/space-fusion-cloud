package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.web.multipart.MultipartFile;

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
     * @param datasetId 数据集ID
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<?> uploadFile(Long datasetId, MultipartFile file, Long createUserId);
    
    /**
     * 上传单个文件（带进度监听）
     * @param datasetId 数据集ID
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<?> uploadFileWithProgress(Long datasetId, MultipartFile file, Long createUserId);
    
    /**
     * 上传多个文件（每个文件单独请求）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应列表
     */
    CommonResponse<?> uploadMultipleFiles(Long datasetId, MultipartFile[] files, Long createUserId);
    
    /**
     * 批量上传多个文件（单个请求）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<?> uploadMultipleFilesBatch(Long datasetId, MultipartFile[] files, Long createUserId);
    
    /**
     * 批量上传多个文件（带进度监听）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<?> uploadMultipleFilesBatchWithProgress(Long datasetId, MultipartFile[] files, Long createUserId);
    
    /**
     * 使用传统方式上传多个文件（使用临时文件）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    CommonResponse<?> uploadMultipleFilesLegacy(Long datasetId, MultipartFile[] files, Long createUserId);

    /**
     * 解析文档（支持多文件）
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 解析响应
     */
    CommonResponse<?> parseDocuments(Long datasetId, List<String> fileOutIds, Long userId);
    
    /**
     * 解析单个文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 解析响应
     */
    CommonResponse<?> parseDocument(Long datasetId, String fileOutId, Long userId);

    /**
     * 停止解析文档（支持多文件）
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 停止解析响应
     */
    CommonResponse<?> stopParseDocuments(Long datasetId, List<String> fileOutIds, Long userId);
    
    /**
     * 停止解析单个文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 停止解析响应
     */
    CommonResponse<?> stopParseDocument(Long datasetId, String fileOutId, Long userId);

    /**
     * 删除文档（支持多文件）
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 删除响应
     */
    CommonResponse<?> deleteDocuments(Long datasetId, List<String> fileOutIds, Long userId);
    
    /**
     * 删除单个文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 删除响应
     */
    CommonResponse<?> deleteDocument(Long datasetId, String fileOutId, Long userId);

    /**
     * 获取文档列表
     * @param datasetId 数据集ID（内部ID）
     * @param keywords 搜索关键词
     * @param page 当前页码
     * @param pageSize 每页大小
     * @param queryParams 其他查询参数
     * @return 文档列表
     */
    CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(Long datasetId, String keywords, Integer page, Integer pageSize, Map<String, Object> queryParams);
    
    /**
     * 获取文档列表（简化版）
     * @param datasetId 数据集ID（内部ID）
     * @param queryParams 查询参数
     * @return 文档列表
     */
    CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(Long datasetId, Map<String, Object> queryParams);
}
