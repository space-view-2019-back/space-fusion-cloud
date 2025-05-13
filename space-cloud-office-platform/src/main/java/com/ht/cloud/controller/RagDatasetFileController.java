package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dtflys.forest.callback.OnProgress;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 知识库数据集文件管理控制器
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库数据集文件管理控制器", satellite = false)
@RequestMapping("/ragDatasetFile")
public class RagDatasetFileController {

    @Autowired
    private IBRagDatasetService ragDatasetService;

    @Autowired
    private IBRagDatasetFileService ragDatasetFileService;
    
    @Autowired
    private DocumentManagementClient documentManagementClient;
    
    /**
     * 上传单个文件到知识库数据集（使用流式上传，不创建临时文件）
     * @param datasetId 数据集ID
     * @param file 上传的文件
     * @return 上传结果
     */
    @PostMapping("/upload/{datasetId}")
    public CommonResponse<DocumentManagementResponse> uploadFile(
            @PathVariable("datasetId") String datasetId,
            @RequestParam("file") MultipartFile file) {
        try {
            // 调用服务层方法上传文件
            DocumentManagementResponse response = ragDatasetFileService.uploadFile(
                    datasetId, file, getCurrentUserId());
            
            return CommonResponse.success(response);
        } catch (Exception e) {
            log.error("上传文件到知识库数据集失败", e);
            return CommonResponse.error("上传文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传单个文件到知识库数据集（带上传进度监听）
     * @param datasetId 数据集ID
     * @param file 上传的文件
     * @return 上传结果
     */
    @PostMapping("/upload/progress/{datasetId}")
    public CommonResponse<DocumentManagementResponse> uploadFileWithProgress(
            @PathVariable("datasetId") String datasetId,
            @RequestParam("file") MultipartFile file) {
        try {
            // 调用服务层方法上传文件（带进度监听）
            DocumentManagementResponse response = ragDatasetFileService.uploadFileWithProgress(
                    datasetId, file, getCurrentUserId());
            
            return CommonResponse.success(response);
        } catch (Exception e) {
            log.error("上传文件到知识库数据集失败", e);
            return CommonResponse.error("上传文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传多个文件到知识库数据集（使用流式上传）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @PostMapping("/uploads/{datasetId}")
    public CommonResponse<List<DocumentManagementResponse>> uploadMultipleFiles(
            @PathVariable("datasetId") String datasetId,
            @RequestParam("files") MultipartFile[] files) {
        try {
            // 调用服务层方法上传多个文件
            List<DocumentManagementResponse> responses = ragDatasetFileService.uploadMultipleFiles(
                    datasetId, files, getCurrentUserId());
            
            return CommonResponse.success(responses);
        } catch (Exception e) {
            log.error("上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传多个文件到知识库数据集（批量流式上传，单个请求）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @PostMapping("/uploads/batch/{datasetId}")
    public CommonResponse<DocumentManagementResponse> uploadMultipleFilesBatch(
            @PathVariable("datasetId") String datasetId,
            @RequestParam("files") MultipartFile[] files) {
        try {
            // 调用服务层方法批量上传多个文件
            DocumentManagementResponse response = ragDatasetFileService.uploadMultipleFilesBatch(
                    datasetId, files, getCurrentUserId());
            
            return CommonResponse.success(response);
        } catch (Exception e) {
            log.error("批量上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("批量上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传多个文件到知识库数据集（批量流式上传，带上传进度）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @PostMapping("/uploads/batch/progress/{datasetId}")
    public CommonResponse<DocumentManagementResponse> uploadMultipleFilesBatchWithProgress(
            @PathVariable("datasetId") String datasetId,
            @RequestParam("files") MultipartFile[] files) {
        try {
            // 调用服务层方法批量上传多个文件（带进度监听）
            DocumentManagementResponse response = ragDatasetFileService.uploadMultipleFilesBatchWithProgress(
                    datasetId, files, getCurrentUserId());
            
            return CommonResponse.success(response);
        } catch (Exception e) {
            log.error("批量上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("批量上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传多个文件到知识库数据集（传统方式，使用临时文件）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @PostMapping("/uploads/legacy/{datasetId}")
    public CommonResponse<DocumentManagementResponse> uploadMultipleFilesLegacy(
            @PathVariable("datasetId") String datasetId,
            @RequestParam("files") MultipartFile[] files) {
        try {
            // 调用服务层方法上传多个文件（使用临时文件）
            DocumentManagementResponse response = ragDatasetFileService.uploadMultipleFilesLegacy(
                    datasetId, files, getCurrentUserId());
            
            return CommonResponse.success(response);
        } catch (Exception e) {
            log.error("上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取当前登录用户ID
     * @return 当前用户ID
     */
    private Long getCurrentUserId() {
        // 这里暂时返回一个模拟值，实际应用中应该从安全上下文获取
        return SpaceFusionStpUtil.getLoginId();
    }
}
