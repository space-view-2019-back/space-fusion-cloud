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
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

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
    @PostMapping("/upload")
    public CommonResponse<?> uploadFile(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("file") MultipartFile file) {
        return ragDatasetFileService.uploadFile(datasetId, file, getCurrentUserId());
    }
    
    /**
     * 上传单个文件到知识库数据集（带上传进度监听）
     * @param datasetId 数据集ID
     * @param file 上传的文件
     * @return 上传结果
     */
/*    @PostMapping("/upload/progress")
    public CommonResponse<?> uploadFileWithProgress(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("file") MultipartFile file) {
        return ragDatasetFileService.uploadFileWithProgress(datasetId, file, getCurrentUserId());
    }
    */
    /**
     * 上传多个文件到知识库数据集（使用流式上传）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
/*    @PostMapping("/uploads")
    public CommonResponse<?> uploadMultipleFiles(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFiles(datasetId, files, getCurrentUserId());
    }*/
    
    /**
     * 上传多个文件到知识库数据集（批量流式上传，单个请求）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @PostMapping("/uploads/batch")
    public CommonResponse<?> uploadMultipleFilesBatch(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFilesBatch(datasetId, files, getCurrentUserId());
    }
    
    /**
     * 上传多个文件到知识库数据集（批量流式上传，带上传进度）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
/*    @PostMapping("/uploads/batch/progress")
    public CommonResponse<?> uploadMultipleFilesBatchWithProgress(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFilesBatchWithProgress(datasetId, files, getCurrentUserId());
    }*/
    
    /**
     * 上传多个文件到知识库数据集（传统方式，使用临时文件）
     * @param datasetId 数据集ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
/*    @PostMapping("/uploads/legacy")
    public CommonResponse<?> uploadMultipleFilesLegacy(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFilesLegacy(datasetId, files, getCurrentUserId());
    }*/
    
    /**
     * 解析文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutId 文件外部ID
     * @return 解析结果
     */
    @PostMapping("/parse")
    public CommonResponse<?> parseDocument(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.parseDocument(datasetId, fileOutId, getCurrentUserId());
    }
    
    /**
     * 停止解析文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutId 文件外部ID
     * @return 停止解析结果
     */
    @PostMapping("/stopParse")
    public CommonResponse<?> stopParseDocument(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.stopParseDocument(datasetId, fileOutId, getCurrentUserId());
    }
    
    /**
     * 删除文档
     * @param datasetId 数据集ID
     * @param fileOutId 文件外部ID
     * @return 删除结果
     */
    @PostMapping("/delete")
    public CommonResponse<?> deleteDocument(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.deleteDocument(datasetId, fileOutId, getCurrentUserId());
    }
    
    /**
     * 获取当前登录用户ID
     * @return 用户ID
     */
    private Long getCurrentUserId() {
        return Long.valueOf(SpaceFusionStpUtil.getLoginId().toString());
    }

    /**
     * 获取文档列表
     * @param datasetId 数据集ID
     * @param keywords 关键词搜索
     * @param page 页码
     * @param pageSize 每页大小
     * @return 文档列表
     */
    @PostMapping("/list")
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(
            @RequestParam("datasetId") Long datasetId,
            @RequestParam(value = "keywords", required = false) String keywords,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize) {
        return ragDatasetFileService.listDocuments(datasetId, keywords, page, pageSize, null);
    }
    
    /**
     * 获取文档列表（高级查询）
     * @param datasetId 数据集ID
     * @param queryParams 查询参数
     * @return 文档列表
     */
    @PostMapping("/listAdvanced")
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsAdvanced(
            @RequestParam("datasetId") Long datasetId,
            @RequestBody(required = false) Map<String, Object> queryParams) {
        return ragDatasetFileService.listDocuments(datasetId, queryParams);
    }

    /**
     * 批量解析文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutIds 文件外部ID列表
     * @return 解析结果
     */
    @PostMapping("/batchParse")
    public CommonResponse<?> parseDocuments(
            @RequestParam("datasetId") Long datasetId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.parseDocuments(datasetId, fileOutIds, getCurrentUserId());
    }
    
    /**
     * 批量停止解析文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutIds 文件外部ID列表
     * @return 停止解析结果
     */
    @PostMapping("/batchStopParse")
    public CommonResponse<?> stopParseDocuments(
            @RequestParam("datasetId") Long datasetId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.stopParseDocuments(datasetId, fileOutIds, getCurrentUserId());
    }
    
    /**
     * 批量删除文档
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutIds 文件外部ID列表
     * @return 删除结果
     */
    @PostMapping("/batchDelete")
    public CommonResponse<?> deleteDocuments(
            @RequestParam("datasetId") Long datasetId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.deleteDocuments(datasetId, fileOutIds, getCurrentUserId());
    }
}
