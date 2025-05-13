package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDatasetFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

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
    DocumentManagementResponse uploadFile(String datasetId, MultipartFile file, Long createUserId);
    
    /**
     * 上传单个文件（带进度监听）
     * @param datasetId 数据集ID
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    DocumentManagementResponse uploadFileWithProgress(String datasetId, MultipartFile file, Long createUserId);
    
    /**
     * 上传多个文件（每个文件单独请求）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应列表
     */
    List<DocumentManagementResponse> uploadMultipleFiles(String datasetId, MultipartFile[] files, Long createUserId);
    
    /**
     * 批量上传多个文件（单个请求）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    DocumentManagementResponse uploadMultipleFilesBatch(String datasetId, MultipartFile[] files, Long createUserId);
    
    /**
     * 批量上传多个文件（带进度监听）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    DocumentManagementResponse uploadMultipleFilesBatchWithProgress(String datasetId, MultipartFile[] files, Long createUserId);
    
    /**
     * 使用传统方式上传多个文件（使用临时文件）
     * @param datasetId 数据集ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    DocumentManagementResponse uploadMultipleFilesLegacy(String datasetId, MultipartFile[] files, Long createUserId);
}
