package com.ht.cloud.controller;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dtflys.forest.callback.OnProgress;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementRequest;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.vo.rag.BRagDatasetFilePageVo;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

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
     * @param datasetOutId 数据集外部ID
     * @param file 上传的文件
     * @return 上传结果
     */
    @SatPermission(apiDesc = "上传单个文件到知识库数据集", satellite = false)
    @PostMapping("/upload")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFile(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("file") MultipartFile file) {
        return ragDatasetFileService.uploadFile(datasetOutId, file, getCurrentUserId());
    }
    
    /**
     * 上传单个文件到知识库数据集（带上传进度监听）
     * @param datasetOutId 数据集外部ID
     * @param file 上传的文件
     * @return 上传结果
     */
    @PostMapping("/upload/progress")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFileWithProgress(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("file") MultipartFile file) {
        return ragDatasetFileService.uploadFileWithProgress(datasetOutId, file, getCurrentUserId());
    }
    
    /**
     * 上传多个文件到知识库数据集（使用流式上传）
     * @param datasetOutId 数据集外部ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @PostMapping("/uploads")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFiles(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFiles(datasetOutId, files, getCurrentUserId());
    }
    
    /**
     * 上传多个文件到知识库数据集（批量流式上传，单个请求）
     * @param datasetOutId 数据集外部ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @SatPermission(apiDesc = "上传多个文件到知识库数据集", satellite = false)
    @PostMapping("/uploads/batch")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesBatch(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFilesBatch(datasetOutId, files, getCurrentUserId());
    }
    
    /**
     * 上传多个文件到知识库数据集（批量流式上传，带上传进度）
     * @param datasetOutId 数据集外部ID
     * @param files 上传的多个文件
     * @return 上传结果
     */
    @PostMapping("/uploads/batch/progress")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesBatchWithProgress(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFilesBatchWithProgress(datasetOutId, files, getCurrentUserId());
    }
    
    /**
     * 上传多个文件到知识库数据集（传统方式，使用临时文件）
     * @param datasetOutId 数据集外部ID
     * @param files 上传的多个文件
     * @return 上传结果
     * 可用
     */
    @SatPermission(apiDesc = "上传多个文件到知识库数据集（传统方式，使用临时文件）", satellite = false)
    @PostMapping("/uploads/legacy")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesLegacy(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("files") MultipartFile[] files) {
        return ragDatasetFileService.uploadMultipleFilesLegacy(datasetOutId, files, getCurrentUserId());
    }
    
    /**
     * 解析文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @return 解析结果
     */
    @SatPermission(apiDesc = "解析文档", satellite = false)
    @PostMapping("/parse")
    public CommonResponse<?> parseDocument(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.parseDocument(datasetOutId, fileOutId, getCurrentUserId());
    }
    
    /**
     * 停止解析文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @return 停止解析结果
     */
    @SatPermission(apiDesc = "停止解析文档", satellite = false)
    @PostMapping("/stopParse")
    public CommonResponse<?> stopParseDocument(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.stopParseDocument(datasetOutId, fileOutId, getCurrentUserId());
    }
    
    /**
     * 删除文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @return 删除结果
     */
    @SatPermission(apiDesc = "删除文档", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> deleteDocument(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.deleteDocument(datasetOutId, fileOutId, getCurrentUserId());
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
     * @param datasetOutId 数据集外部ID
     * @param keywords 关键词搜索
     * @param page 页码
     * @param pageSize 每页大小
     * @return 文档列表
     */
    @SatPermission(apiDesc = "获取文档列表", satellite = false)
    @PostMapping("/list")
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam(value = "keywords", required = false) String keywords,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize) {
        return ragDatasetFileService.listDocuments(datasetOutId, keywords, page, pageSize, null);
    }
    
    /**
     * 获取文档列表（高级查询）
     * @param datasetOutId 数据集外部ID
     * @param queryParams 查询参数
     * @return 文档列表
     */
    @SatPermission(apiDesc = "获取文档列表（高级查询）", satellite = false)
    @PostMapping("/listAdvanced")
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsAdvanced(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody(required = false) Map<String, Object> queryParams) {
        return ragDatasetFileService.listDocuments(datasetOutId, queryParams);
    }


    /**
     * 获取文档列表（本地）
     * @param datasetOutId 数据集外部ID
     * @param keywords 关键词搜索
     * @param page 页码
     * @param pageSize 每页大小
     * @return 文档列表
     */
    @SatPermission(apiDesc = "获取文档列表（本地）", satellite = false)
    @PostMapping("/localList")
    public CommonResponse<Page<BRagDatasetFilePageVo>> localListDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam(value = "keywords", required = false) String keywords,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize) {
        try {
            // 调用service层方法查询本地数据库
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<BRagDatasetFilePageVo> resultPage = 
                    ragDatasetFileService.localListDocuments(datasetOutId, keywords, page, pageSize);
            
            return CommonResponse.success(resultPage);
        } catch (Exception e) {
            log.error("获取本地文档列表失败: {}", e.getMessage(), e);
            return CommonResponse.error("获取本地文档列表失败: " + e.getMessage());
        }
    }

    /**
     * 批量解析文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @return 解析结果
     */
    @SatPermission(apiDesc = "批量解析文档", satellite = false)
    @PostMapping("/batchParse")
    public CommonResponse<?> parseDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.parseDocuments(datasetOutId, fileOutIds, getCurrentUserId());
    }
    
    /**
     * 批量停止解析文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @return 停止解析结果
     */
    @SatPermission(apiDesc = "批量停止解析文档", satellite = false)
    @PostMapping("/batchStopParse")
    public CommonResponse<?> stopParseDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.stopParseDocuments(datasetOutId, fileOutIds, getCurrentUserId());
    }
    
    /**
     * 批量删除文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @return 删除结果
     */
    @SatPermission(apiDesc = "批量删除文档", satellite = false)
    @PostMapping("/batchDelete")
    public CommonResponse<?> deleteDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.deleteDocuments(datasetOutId, fileOutIds, getCurrentUserId());
    }

    /**
     * 下载文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @return 文件字节数组
     */
    @SatPermission(apiDesc = "下载文档", satellite = false)
    @PostMapping(value = "/download", produces = "application/octet-stream")
    public ResponseEntity<byte[]> downloadDocument(
            @RequestParam(value = "datasetOutId", required = false) String datasetOutId,
            @RequestParam("fileOutId") String fileOutId,
            @RequestParam(value = "fileName", required = false) String fileName) {
        try {
            if(StrUtil.isBlank(datasetOutId)){
                BRagDatasetFile fileRecord = ragDatasetFileService.lambdaQuery()
                        .eq(BRagDatasetFile::getDatasetOutId, datasetOutId)
                        .eq(BRagDatasetFile::getFileOutId, fileOutId)
                        .one();
                datasetOutId = fileRecord.getDatasetOutId();
            }

            byte[] fileData = ragDatasetFileService.downloadDocument(datasetOutId, fileOutId);
            
            if (fileData == null || fileData.length == 0) {
                return ResponseEntity.notFound().build();
            }
            
            // 如果没有提供文件名，使用fileOutId作为默认文件名
            String downloadFileName = (fileName != null && !fileName.isEmpty()) ? fileName : fileOutId;
            // 对文件名进行URL编码
            String encodedFileName = URLEncoder.encode(downloadFileName, "UTF-8").replaceAll("\\+", "%20");
            
            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentLength(fileData.length);
            
            return new ResponseEntity<>(fileData, headers, HttpStatus.OK);
        } catch (Exception e) {
            log.error("文件下载失败: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 下载文档（增强版，自动获取原始文件名）
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @return 文件字节数组
     */
    @SatPermission(apiDesc = "下载文档（增强版）", satellite = false)
    @PostMapping(value = "/downloadWithOriginalName", produces = "application/octet-stream")
    public ResponseEntity<byte[]> downloadDocumentWithOriginalName(
            @RequestParam(value = "datasetOutId", required = false) String datasetOutId,
            @RequestParam("fileOutId") String fileOutId) {
        try {
            // 查询本地数据库获取文件的原始名称
            BRagDatasetFile fileRecord = ragDatasetFileService.lambdaQuery()
                    .eq(BRagDatasetFile::getFileOutId, fileOutId)
                    .one();

            if(StrUtil.isBlank(datasetOutId)){
                datasetOutId = fileRecord.getDatasetOutId();
            }
            
            String fileName = null;
            if (fileRecord != null && fileRecord.getFileName() != null && !fileRecord.getFileName().isEmpty()) {
                fileName = fileRecord.getFileName();
                log.info("从本地数据库获取到原始文件名: {}", fileName);
            }
            
            // 获取文件数据
            byte[] fileData = ragDatasetFileService.downloadDocument(datasetOutId, fileOutId);
            
            if (fileData == null || fileData.length == 0) {
                log.warn("文件数据为空，数据集ID: {}, 文件ID: {}", datasetOutId, fileOutId);
                return ResponseEntity.notFound().build();
            }
            
            // 如果数据库中没有文件名，则使用从RagFlow API获取的文件信息
            if (fileName == null) {
                try {
                    // 通过查询文档列表获取文件信息
                    Map<String, Object> queryParams = new HashMap<>();
                    queryParams.put("id", fileOutId);
                    DocumentManagementResponse listResponse = documentManagementClient.listDocuments(datasetOutId, queryParams);
                    
                    if (listResponse.isSuccess() && listResponse.getData() != null) {
                        DocumentManagementResponse.ListDocumentsResponseData responseData = 
                                listResponse.getData(DocumentManagementResponse.ListDocumentsResponseData.class);
                        
                        if (responseData != null && responseData.getDocs() != null && !responseData.getDocs().isEmpty()) {
                            DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo docInfo = responseData.getDocs().get(0);
                            if (docInfo.getName() != null && !docInfo.getName().isEmpty()) {
                                fileName = docInfo.getName();
                                log.info("从RagFlow API获取到文件名: {}", fileName);
                            }
                        }
                    }
                } catch (Exception ex) {
                    log.warn("获取文件信息失败: {}", ex.getMessage());
                }
            }
            
            // 如果仍然没有文件名，使用fileOutId作为默认文件名
            if (fileName == null || fileName.isEmpty()) {
                fileName = fileOutId;
                log.info("使用fileOutId作为默认文件名: {}", fileName);
            }
            
            // 对文件名进行URL编码
            String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
            
            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentLength(fileData.length);
            
            return new ResponseEntity<>(fileData, headers, HttpStatus.OK);
        } catch (Exception e) {
            log.error("增强版文件下载失败: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 使用Map方式批量上传文件（byte[]数组版本）
     * @param datasetOutId 数据集外部ID
     * @param fileMap 文件Map，键为文件名，值为文件内容
     * @return 上传结果
     */
    @SatPermission(apiDesc = "Map方式批量上传文件", satellite = false)
    @PostMapping("/uploads/byMap")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFilesByMap(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody Map<String, byte[]> fileMap) {
        return ragDatasetFileService.uploadFilesByMap(datasetOutId, fileMap, getCurrentUserId());
    }
    
    /**
     * 使用Map方式批量上传文件（带上传进度）
     * @param datasetOutId 数据集外部ID
     * @param fileMap 文件Map，键为文件名，值为文件内容
     * @return 上传结果
     */
    @SatPermission(apiDesc = "Map方式批量上传文件(带进度)", satellite = false)
    @PostMapping("/uploads/byMap/progress")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFilesByMapWithProgress(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody Map<String, byte[]> fileMap) {
        return ragDatasetFileService.uploadFilesByMapWithProgress(datasetOutId, fileMap, getCurrentUserId());
    }

    /**
     * 根据文件外部文件ID获取数据集外部ID
     */
    @SatPermission(apiDesc = "根据文件外部文件ID获取数据集外部ID", satellite = false)
    @PostMapping("/getDatasetOutIdByFileOutId")
    public CommonResponse<String> getDatasetOutIdByFileOutId(@RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.getDatasetOutIdByFileOutId(fileOutId);
    }

    /**
     * 更新文档名称
     * @param fileOutId 文件外部ID
     * @param name 新的文件名称
     * @return 更新结果
     */
    @SatPermission(apiDesc = "更新文档名称", satellite = false)
    @PostMapping("/updateDocumentName")
    public CommonResponse<?> updateDocumentName(
            @RequestParam("fileOutId") String fileOutId,
            @RequestParam("name") String name) {
        try {
            // 参数校验
            if (StrUtil.isBlank(fileOutId)) {
                return CommonResponse.error("文件ID不能为空");
            }
            
            if (StrUtil.isBlank(name)) {
                return CommonResponse.error("文件名称不能为空");
            }
            
            // 根据fileOutId获取datasetOutId
            CommonResponse<String> datasetOutIdResponse = ragDatasetFileService.getDatasetOutIdByFileOutId(fileOutId);
            if (!datasetOutIdResponse.isStatus()) {
                return CommonResponse.error("未找到对应的数据集，请确认文件ID是否正确");
            }
            
            String datasetOutId = datasetOutIdResponse.getInfo();
            if (StrUtil.isBlank(datasetOutId)) {
                return CommonResponse.error("数据集ID为空，请确认文件ID是否正确");
            }
            
            // 创建更新请求
            DocumentManagementRequest.UpdateDocumentRequest request = new DocumentManagementRequest.UpdateDocumentRequest();
            request.setName(name);
            
            // 调用API更新文档名称
            DocumentManagementResponse response = documentManagementClient.updateDocument(datasetOutId, fileOutId, request);
            
            if (!response.isSuccess()) {
                log.error("更新文档名称失败: {}", response.getMessage());
                return CommonResponse.error("更新文档名称失败: " + response.getMessage());
            }
            
            // 更新本地数据库中的文件名称
            BRagDatasetFile fileRecord = ragDatasetFileService.lambdaQuery()
                    .eq(BRagDatasetFile::getFileOutId, fileOutId)
                    .one();
            
            if (fileRecord != null) {
                fileRecord.setFileName(name);
                ragDatasetFileService.updateById(fileRecord);
                log.info("成功更新本地数据库中文件名称, fileOutId: {}, 新名称: {}", fileOutId, name);
            } else {
                log.warn("本地数据库中未找到文件记录, fileOutId: {}", fileOutId);
            }
            
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("更新文档名称失败", e);
            return CommonResponse.error("更新文档名称失败: " + e.getMessage());
        }
    }
}
