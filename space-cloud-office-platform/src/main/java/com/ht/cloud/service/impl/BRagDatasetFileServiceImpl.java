package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dtflys.forest.callback.OnProgress;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.dao.mapper.BRagDatasetFileMapper;
import com.ht.cloud.enums.RagDatasetFileTypeEnum;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementRequest;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.vo.rag.BRagDatasetFilePageVo;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.ht.cloud.utils.RagFileUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ResponseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.HashMap;

/**
 * <p>
 * 知识库主表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Slf4j
@Service
public class BRagDatasetFileServiceImpl extends ServiceImpl<BRagDatasetFileMapper, BRagDatasetFile> implements IBRagDatasetFileService {

    @Autowired
    private DocumentManagementClient documentManagementClient;

    @Autowired
    private IBRagDatasetService ragDatasetService;
    
    /**
     * 上传单个文件（流式上传）
     * @param datasetOutId 数据集外部ID
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFile(String datasetOutId, MultipartFile file, Long createUserId) {
        try {
            // 获取文件名
            String fileName = file.getOriginalFilename();
            if (fileName == null || fileName.isEmpty()) {
                fileName = "unknown_file";
            }
            
            // 使用流式上传
            DocumentManagementResponse response;
            try (InputStream inputStream = file.getInputStream()) {
                // 调用RagFlow客户端直接上传输入流，保留原始文件名
                response = documentManagementClient.uploadInputStream(
                        datasetOutId, 
                        inputStream, 
                        fileName);
            }

            // 如果上传失败，返回错误信息
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }

            // 保存上传记录
            saveUploadRecord(datasetOutId, fileName, response, createUserId);
            
            // 转换响应数据并直接返回
            List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                    response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
            
            return CommonResponse.success(uploadResults);
        } catch (Exception e) {
            log.error("上传文件到知识库数据集失败", e);
            return CommonResponse.error("上传文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传单个文件（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFileWithProgress(String datasetOutId, MultipartFile file, Long createUserId) {
        try {
            // 创建临时文件
            TempFileResult tempResult = createTempFile(file);
            final String fileName = file.getOriginalFilename() != null && !file.getOriginalFilename().isEmpty() ? 
                                   file.getOriginalFilename() : "unknown_file";
            
            try {
                // 调用RagFlow客户端上传文件，带进度监听
                DocumentManagementResponse response = documentManagementClient.uploadDocument(
                        datasetOutId, 
                        tempResult.getTempFile(),
                        fileName,
                        progress -> {
                            log.info("文件 {} 上传进度: {}%", 
                                    fileName,
                                    Math.round(progress.getRate() * 100));
                        });
                
                // 如果上传失败，返回错误信息
                if (!response.isSuccess()) {
                    return CommonResponse.error(response.getMessage());
                }
                
                // 保存上传记录
                saveUploadRecord(datasetOutId, fileName, response, createUserId);
                
                // 转换响应数据并直接返回
                List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                        response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
                
                return CommonResponse.success(uploadResults);
            } finally {
                // 删除临时文件和目录
                deleteTempFileAndDir(tempResult);
            }
        } catch (Exception e) {
            log.error("上传文件到知识库数据集失败", e);
            return CommonResponse.error("上传文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传多个文件（每个文件单独请求）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应列表
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFiles(String datasetOutId, MultipartFile[] files, Long createUserId) {
        try {
            List<DocumentManagementResponse> responses = new ArrayList<>();
            List<DocumentManagementResponse.UploadDocumentResponseData> resultList = new ArrayList<>();
            int successCount = 0;
            StringBuilder errorMessages = new StringBuilder();
            
            // 逐个上传文件
            for (MultipartFile file : files) {
                String fileName = file.getOriginalFilename();
                if (fileName == null || fileName.isEmpty()) {
                    fileName = "unknown_file";
                }
                
                try (InputStream inputStream = file.getInputStream()) {
                    // 调用RagFlow客户端上传输入流
                    DocumentManagementResponse response = documentManagementClient.uploadInputStream(
                            datasetOutId, 
                            inputStream, 
                            fileName);
                    
                    if (response.isSuccess()) {
                        // 保存上传记录
                        saveUploadRecord(datasetOutId, fileName, response, createUserId);
                        successCount++;
                        
                        // 将上传成功的文件响应数据添加到结果列表
                        List<DocumentManagementResponse.UploadDocumentResponseData> uploadData = 
                                response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
                        if (uploadData != null && !uploadData.isEmpty()) {
                            resultList.addAll(uploadData);
                        }
                    } else {
                        errorMessages.append("文件 ").append(fileName)
                                .append(" 上传失败: ").append(response.getMessage())
                                .append("; ");
                    }
                    
                    responses.add(response);
                } catch (Exception e) {
                    log.error("上传文件 {} 失败", fileName, e);
                    errorMessages.append("文件 ").append(fileName)
                            .append(" 上传失败: ").append(e.getMessage())
                            .append("; ");
                }
            }
            
            if (successCount == files.length) {
                return CommonResponse.success(resultList);
            } else if (successCount > 0) {
                // 使用带消息的成功响应
                String successMessage = "部分文件上传成功: " + successCount + "/" + files.length + " 成功上传";
                CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> response = new CommonResponse<>(
                        true, 
                        ResponseEnum.OK, 
                        successMessage, 
                        resultList);
                return response;
            } else {
                return CommonResponse.error("所有文件上传失败: " + errorMessages.toString());
            }
        } catch (Exception e) {
            log.error("上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 批量上传多个文件（单个请求）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesBatch(String datasetOutId, MultipartFile[] files, Long createUserId) {
        try {
            if (files == null || files.length == 0) {
                return CommonResponse.error("文件列表不能为空");
            }
            
            // 创建文件名到字节数组的映射
            Map<String, byte[]> fileMap = new HashMap<>();
            
            // 将MultipartFile转换为字节数组，并放入Map中
            for (MultipartFile file : files) {
                String fileName = file.getOriginalFilename();
                if (fileName == null || fileName.isEmpty()) {
                    fileName = "unknown_file_" + UUID.randomUUID().toString();
                }
                
                // 读取文件字节数组
                byte[] fileBytes = file.getBytes();
                fileMap.put(fileName, fileBytes);
            }
            
            log.info("批量上传多个文件（单个请求），数据集ID: {}，文件数: {}", datasetOutId, fileMap.size());
            
            // 调用RagFlow客户端上传文件Map
            DocumentManagementResponse response = documentManagementClient.uploadByteArrayMap(
                    datasetOutId,
                    fileMap);

            // 如果上传失败，返回错误信息
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }

            // 处理上传响应
            processUploadResponse(datasetOutId, response, fileMap.keySet(), createUserId);

            // 转换响应数据并直接返回
            List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                    response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
            
            return CommonResponse.success(uploadResults);
        } catch (Exception e) {
            log.error("批量上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("批量上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 批量上传多个文件（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesBatchWithProgress(String datasetOutId, MultipartFile[] files, Long createUserId) {
        try {
            if (files == null || files.length == 0) {
                return CommonResponse.error("文件列表不能为空");
            }
            
            // 创建文件名到字节数组的映射
            Map<String, byte[]> fileMap = new HashMap<>();
            
            // 将MultipartFile转换为字节数组，并放入Map中
            for (MultipartFile file : files) {
                String fileName = file.getOriginalFilename();
                if (fileName == null || fileName.isEmpty()) {
                    fileName = "unknown_file_" + UUID.randomUUID().toString();
                }
                
                // 读取文件字节数组
                byte[] fileBytes = file.getBytes();
                fileMap.put(fileName, fileBytes);
            }
            
            log.info("批量上传多个文件（使用Map方式，带进度监听），数据集ID: {}，文件数: {}", datasetOutId, fileMap.size());
            
            return uploadFilesByMapWithProgress(datasetOutId, fileMap, createUserId);
        } catch (Exception e) {
            log.error("批量上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("批量上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 使用传统方式上传多个文件（使用临时文件）
     * @param datasetOutId 数据集外部ID
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesLegacy(String datasetOutId, MultipartFile[] files, Long createUserId) {
        try {
            // 校验知识库是否已初始化完毕
            if (!ragDatasetService.isDatasetInitialized(datasetOutId)) {
                return CommonResponse.error("知识库数据集未初始化完毕，请稍后再试");
            }

            if(Objects.isNull(files) || files.length == 0){
                return CommonResponse.error("上传文件列表不能为空");
            }
            // 校验文件后缀
            List<String> fileNameListToCheck = new ArrayList<>();
            for (MultipartFile file : files) {
                String fileName = file.getOriginalFilename();
                fileNameListToCheck.add(fileName);
            }
            CommonResponse<?> checkFilesTypeResponse = RagFileUtil.checkFilesType(fileNameListToCheck);
            if(!checkFilesTypeResponse.isStatus()){
                return CommonResponse.error(checkFilesTypeResponse.getMsg());
            }

            List<TempFileResult> tempResults = new ArrayList<>();
            List<File> tempFiles = new ArrayList<>();
            List<String> fileNames = new ArrayList<>();
            
            // 创建多个临时文件
            for (MultipartFile file : files) {
                TempFileResult tempResult = createTempFile(file);
                tempResults.add(tempResult);
                tempFiles.add(tempResult.getTempFile());
                
                String fileName = file.getOriginalFilename();
                if (fileName == null || fileName.isEmpty()) {
                    fileName = "unknown_file";
                }
                fileNames.add(fileName);
            }
            
            try {
                // 调用RagFlow客户端上传多个文件
                DocumentManagementResponse response = documentManagementClient.uploadDocuments(datasetOutId, tempFiles);
                
                // 如果上传失败，返回错误信息
                if (!response.isSuccess()) {
                    return CommonResponse.error(response.getMessage());
                }
                
                // 保存上传记录（如果有多个文件ID，需要遍历保存）
                if (response.getData() != null && response.getData() instanceof List) {
                    List<?> dataList = (List<?>) response.getData();
                    for (int i = 0; i < dataList.size() && i < fileNames.size(); i++) {
                        Object data = dataList.get(i);
                        if (data instanceof Map) {
                            Map<?, ?> map = (Map<?, ?>) data;
                            String fileOutId = map.get("id") != null ? map.get("id").toString() : null;
                            String fileNameOut = map.get("name") != null ? map.get("name").toString() : null;
                            saveUploadRecord(datasetOutId, fileNameOut, fileOutId, createUserId, RagDatasetFileTypeEnum.USER);
                        }
                    }
                }
                
                // 转换响应数据并直接返回
                List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                        response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
                
                return CommonResponse.success(uploadResults);
            } finally {
                // 删除所有临时文件和目录
                for (TempFileResult tempResult : tempResults) {
                    deleteTempFileAndDir(tempResult);
                }
            }
        } catch (Exception e) {
            log.error("上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 临时文件结果类，包含临时文件和临时目录
     */
    private static class TempFileResult {
        private final File tempFile;
        private final Path tempDir;
        
        public TempFileResult(File tempFile, Path tempDir) {
            this.tempFile = tempFile;
            this.tempDir = tempDir;
        }
        
        public File getTempFile() {
            return tempFile;
        }
        
        public Path getTempDir() {
            return tempDir;
        }
    }
    
    /**
     * 创建临时文件
     * @param file MultipartFile文件
     * @return 临时文件结果，包含临时文件和临时目录
     * @throws IOException IO异常
     */
    private TempFileResult createTempFile(MultipartFile file) throws IOException {
        // 获取原始文件名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            originalFilename = "unknown_file";
        }
        
        // 创建临时目录（添加UUID确保唯一性）
        String tempDirName = "ragflow-upload-" + UUID.randomUUID().toString();
        Path tempDir = Files.createTempDirectory(tempDirName);
        
        // 直接使用原始文件名
        Path tempFilePath = Paths.get(tempDir.toString(), originalFilename);
        File tempFile = tempFilePath.toFile();
        
        // 将MultipartFile写入临时文件
        file.transferTo(tempFile);
        
        return new TempFileResult(tempFile, tempDir);
    }
    
    /**
     * 删除临时文件和目录
     * @param tempResult 临时文件结果
     */
    private void deleteTempFileAndDir(TempFileResult tempResult) {
        if (tempResult == null) {
            return;
        }
        
        // 删除临时文件
        if (tempResult.getTempFile() != null && tempResult.getTempFile().exists()) {
            if (!tempResult.getTempFile().delete()) {
                log.warn("删除临时文件失败：{}", tempResult.getTempFile().getAbsolutePath());
            }
        }
        
        // 删除临时目录
        if (tempResult.getTempDir() != null) {
            try {
                Files.deleteIfExists(tempResult.getTempDir());
            } catch (IOException e) {
                log.warn("删除临时目录失败：{}", tempResult.getTempDir().toString(), e);
            }
        }
    }
    
    /**
     * 获取内部数据集ID
     * @param datasetOutId 外部数据集ID
     * @return 内部数据集ID
     */
    private Long getDatasetId(String datasetOutId) {
        // 查询数据集信息
        BRagDataset ragDataset = ragDatasetService.lambdaQuery()
                .eq(BRagDataset::getDatasetOutId, datasetOutId)
                .one();
        
        if (ragDataset == null) {
            throw new InvalidParamException("未找到指定的数据集：" + datasetOutId);
        }
        
        return ragDataset.getId();
    }
    
    /**
     * 保存上传记录
     * @param datasetOutId 外部数据集ID
     * @param fileName 文件名
     * @param response 上传响应
     * @param createUserId 创建用户ID
     */
    private void saveUploadRecord(String datasetOutId, String fileName, DocumentManagementResponse response, Long createUserId) {
        try {
            if (response.getData() != null) {
                // 通常响应中的data字段包含文件信息，如id等
                Object data = response.getData();
                String fileOutId = null;
                
                // 尝试从响应中获取文件ID
                if (data instanceof List && !((List<?>) data).isEmpty()) {
                    Object firstItem = ((List<?>) data).get(0);
                    if (firstItem instanceof Map) {
                        Map<?, ?> map = (Map<?, ?>) firstItem;
                        if (map.get("id") != null) {
                            fileOutId = map.get("id").toString();
                        }
                    }
                } else if (data instanceof Map) {
                    Map<?, ?> map = (Map<?, ?>) data;
                    if (map.get("id") != null) {
                        fileOutId = map.get("id").toString();
                    }
                }
                
                if (fileOutId != null) {
                    saveUploadRecord(datasetOutId, fileName, fileOutId, createUserId, RagDatasetFileTypeEnum.USER);
                }
            }
        } catch (Exception e) {
            log.error("保存上传记录失败", e);
        }
    }
    
    /**
     * 保存上传记录
     * @param datasetOutId 外部数据集ID
     * @param fileName 文件名
     * @param fileOutId 外部文件ID
     * @param createUserId 创建用户ID
     */
    private void saveUploadRecord(String datasetOutId, String fileName, String fileOutId, Long createUserId, RagDatasetFileTypeEnum ragDatasetFileTypeEnum) {
        if (fileOutId == null) {
            return;
        }
        
        // 获取内部数据集ID
        Long datasetId = getDatasetId(datasetOutId);
        
        BRagDatasetFile record = new BRagDatasetFile();
        record.setDatasetOutId(datasetOutId);
        record.setFileName(fileName);
        record.setFileOutId(fileOutId);
        record.setCreateUserId(createUserId);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateUserId(createUserId);
        record.setUpdateTime(LocalDateTime.now());
        record.setDatasetId(datasetId);
        record.setType(ragDatasetFileTypeEnum);
        
        // 保存记录
        boolean success = save(record);
        
        if (success) {
            if(!RagDatasetFileTypeEnum.DEFAULT.equals(ragDatasetFileTypeEnum)) {    // 不是默认文件才计数
                try {
                    // 调用增加文件数量的方法
                    ragDatasetService.decrFileNum(datasetId, 1);
                    log.info("增加数据集[{}]文件数成功", datasetId);
                } catch (Exception e) {
                    log.error("增加数据集[" + datasetId + "]文件数量失败", e);
                }
            }
        }
    }

    /**
     * 解析文档（支持多文件）
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 解析响应
     */
    @Override
    public CommonResponse<?> parseDocuments(String datasetOutId, List<String> fileOutIds, Long userId) {
        try {
            if (datasetOutId == null) {
                return CommonResponse.error("数据集ID不能为空");
            }
            
            if (fileOutIds == null || fileOutIds.isEmpty()) {
                return CommonResponse.error("文件ID列表不能为空");
            }
            
            // 构建解析请求
            DocumentManagementRequest.ParseDocumentRequest request = new DocumentManagementRequest.ParseDocumentRequest();
            request.setDocument_ids(fileOutIds);
            
            // 调用客户端解析文档
            log.info("开始解析文档，数据集ID: {}, 文件ID列表: {}", datasetOutId, fileOutIds);
            DocumentManagementResponse response = documentManagementClient.parseDocuments(datasetOutId, request);
            
            // 如果解析请求失败，返回错误信息
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }
            
            log.info("文档解析请求成功: {}", fileOutIds);
            
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("解析文档失败", e);
            return CommonResponse.error("解析文档失败: " + e.getMessage());
        }
    }
    
    /**
     * 解析单个文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 解析响应
     */
    @Override
    public CommonResponse<?> parseDocument(String datasetOutId, String fileOutId, Long userId) {
        // 直接调用批量处理方法
        return parseDocuments(datasetOutId, Collections.singletonList(fileOutId), userId);
    }
    
    /**
     * 停止解析文档（支持多文件）
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 停止解析响应
     */
    @Override
    public CommonResponse<?> stopParseDocuments(String datasetOutId, List<String> fileOutIds, Long userId) {
        try {
            if (datasetOutId == null) {
                return CommonResponse.error("数据集ID不能为空");
            }
            
            if (fileOutIds == null || fileOutIds.isEmpty()) {
                return CommonResponse.error("文件ID列表不能为空");
            }
            
            // 构建停止解析请求
            DocumentManagementRequest.StopParsingDocumentsRequest request = new DocumentManagementRequest.StopParsingDocumentsRequest();
            request.setDocument_ids(fileOutIds);

            List<BRagDatasetFile> files = lambdaQuery()
                    .eq(BRagDatasetFile::getDatasetOutId, datasetOutId)
                    .in(BRagDatasetFile::getFileOutId, fileOutIds)
                    .list();

            if (!files.isEmpty()) {
                log.info("stopParseDocuments本地文件记录，文件列表: {}", files.stream().map(BRagDatasetFile::getId).toList());

                boolean anyMatchDefaultFile = files.stream().anyMatch(bRagDatasetFile -> RagDatasetFileTypeEnum.DEFAULT.equals(bRagDatasetFile.getType()));
                if (anyMatchDefaultFile) {
                    return CommonResponse.error("默认文件不能停止解析！！！");
                }
            }
            
            // 调用客户端停止解析文档
            log.info("停止解析文档，数据集ID: {}, 文件ID列表: {}", datasetOutId, fileOutIds);
            DocumentManagementResponse response = documentManagementClient.stopParsingDocuments(datasetOutId, request);
            
            // 如果停止解析请求失败，返回错误信息
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }
            
            log.info("停止文档解析请求成功: {}", fileOutIds);
            
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("停止解析文档失败", e);
            return CommonResponse.error("停止解析文档失败: " + e.getMessage());
        }
    }
    
    /**
     * 停止解析单个文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 停止解析响应
     */
    @Override
    public CommonResponse<?> stopParseDocument(String datasetOutId, String fileOutId, Long userId) {
        // 直接调用批量处理方法
        return stopParseDocuments(datasetOutId, Collections.singletonList(fileOutId), userId);
    }
    
    /**
     * 删除文档（支持多文件）
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 删除响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteDocuments(String datasetOutId, List<String> fileOutIds, Long userId) {
        try {
            if (datasetOutId == null) {
                return CommonResponse.error("数据集ID不能为空");
            }
            
            if (fileOutIds == null || fileOutIds.isEmpty()) {
                return CommonResponse.error("文件ID列表不能为空");
            }

            // 校验知识库是否已初始化完毕
            if (!ragDatasetService.isDatasetInitialized(datasetOutId)) {
                return CommonResponse.error("知识库数据集未初始化完毕，请稍后再试");
            }
            
            // 构建删除文档请求
            DocumentManagementRequest.DeleteDocumentsRequest request = new DocumentManagementRequest.DeleteDocumentsRequest();
            request.setIds(fileOutIds);
            
            // 先删除本地记录
            List<BRagDatasetFile> files = lambdaQuery()
                    .eq(BRagDatasetFile::getDatasetOutId, datasetOutId)
                    .in(BRagDatasetFile::getFileOutId, fileOutIds)
                    .list();
            
            if (!files.isEmpty()) {
                log.info("删除本地文件记录，文件列表: {}", files.stream().map(BRagDatasetFile::getId).toList());

                boolean anyMatchDefaultFile = files.stream().anyMatch(bRagDatasetFile -> RagDatasetFileTypeEnum.DEFAULT.equals(bRagDatasetFile.getType()));
                if(anyMatchDefaultFile){
                    return CommonResponse.error("默认文件不能删除");
                }

                // 批量删除文件记录
                boolean removed = removeByIds(files.stream().map(BRagDatasetFile::getId).toList());
                if (!removed) {
                    log.warn("删除部分本地文件记录失败");
                    throw new InvalidParamException("删除部分本地文件记录失败");
                }
                
                // 获取内部数据集ID
                Long datasetId = getDatasetId(datasetOutId);
                
                // 减少数据集文件计数
                try {
                    // 文件数减去记录数
                    ragDatasetService.decrFileNum(datasetId, -files.size());
                    log.info("减少数据集[{}]文件数成功: {}", datasetId, files.size());
                } catch (Exception e) {
                    log.error("减少数据集文件数量失败", e);
                    throw new InvalidParamException("减少数据集文件数量失败");
                }
            } else {
                log.warn("未找到本地文件记录，只删除远程文档: {}", fileOutIds);
            }
            
            // 然后调用客户端删除远程文档
            log.info("删除远程文档，数据集ID: {}, 文件ID列表: {}", datasetOutId, fileOutIds);
            DocumentManagementResponse response = documentManagementClient.deleteDocuments(datasetOutId, request);
            
            // 如果删除失败则返回错误
            if (!response.isSuccess()) {
                log.error("删除远程文档失败: {}", response.getMessage());
                throw new InvalidParamException("删除远程文档失败");
            }
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("删除文档失败", e);
            throw new InvalidParamException("删除文档失败");
        }
    }
    
    /**
     * 删除单个文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @param userId 用户ID
     * @return 删除响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteDocument(String datasetOutId, String fileOutId, Long userId) {
        // 直接调用批量处理方法
        return deleteDocuments(datasetOutId, Collections.singletonList(fileOutId), userId);
    }
    
    /**
     * 获取文档列表
     * @param datasetOutId 数据集外部ID
     * @param keywords 搜索关键词
     * @param page 当前页码
     * @param pageSize 每页大小
     * @param queryParams 其他查询参数
     * @return 文档列表
     */
    @Override
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(String datasetOutId, String keywords, Integer page, Integer pageSize, Map<String, Object> queryParams) {
        try {
            // 创建查询参数Map（确保引用透传的queryParams）
            Map<String, Object> params = new HashMap<>(queryParams != null ? queryParams : new HashMap<>());
            
            // 设置分页和搜索参数（如果已在queryParams中存在则不覆盖）
            if (keywords != null && !keywords.isEmpty() && !params.containsKey("keywords")) {
                params.put("keywords", keywords);
            }
            if (page != null && page > 0 && !params.containsKey("page")) {
                params.put("page", page);
            }
            if (pageSize != null && pageSize > 0 && !params.containsKey("page_size")) {
                params.put("page_size", pageSize);
            }
            
            // 调用RagFlow客户端获取文档列表
            log.info("获取文档列表，数据集ID: {}, 参数: {}", datasetOutId, params);
            DocumentManagementResponse response = documentManagementClient.listDocuments(datasetOutId, params);
            
            // 如果获取失败，返回错误信息
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }
            
            // 从响应中获取ListDocumentsResponseData
            DocumentManagementResponse.ListDocumentsResponseData responseData = null;
            if (response.getData() != null) {
                if (response.getData() instanceof DocumentManagementResponse.ListDocumentsResponseData) {
                    responseData = (DocumentManagementResponse.ListDocumentsResponseData) response.getData();
                } else {
                    try {
                        // 尝试将data转换为目标类型（处理可能的反序列化问题）
                        ObjectMapper objectMapper = new ObjectMapper();
                        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
                        String jsonStr = objectMapper.writeValueAsString(response.getData());
                        responseData = objectMapper.readValue(jsonStr, DocumentManagementResponse.ListDocumentsResponseData.class);
                    } catch (Exception e) {
                        log.error("转换ListDocumentsResponseData失败", e);
                        return CommonResponse.error("解析文档列表数据失败: " + e.getMessage());
                    }
                }
            }
            
            // 返回成功结果，包含文档列表数据
            return CommonResponse.success(responseData);
        } catch (Exception e) {
            log.error("获取文档列表失败", e);
            return CommonResponse.error("获取文档列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取文档列表（简化版）
     * @param datasetOutId 数据集外部ID
     * @param queryParams 查询参数
     * @return 文档列表
     */
    @Override
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(String datasetOutId, Map<String, Object> queryParams) {
        return listDocuments(datasetOutId, null, null, null, queryParams);
    }

    /**
     * 使用Map方式批量上传文件
     * @param datasetOutId 数据集外部ID
     * @param fileMap 文件Map，键为文件名，值为文件内容字节数组
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFilesByMap(String datasetOutId, Map<String, byte[]> fileMap, Long createUserId) {
        try {
            if (fileMap == null || fileMap.isEmpty()) {
                return CommonResponse.error("文件映射不能为空");
            }

            log.info("使用Map方式上传文件，数据集ID: {}，文件数: {}", datasetOutId, fileMap.size());

            // 调用RagFlow客户端上传文件Map
            DocumentManagementResponse response = documentManagementClient.uploadByteArrayMap(
                    datasetOutId,
                    fileMap);

            // 如果上传失败，返回错误信息
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }

            // 处理上传响应
            processUploadResponse(datasetOutId, response, fileMap.keySet(), createUserId);

            // 转换响应数据并直接返回
            List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                    response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
            
            return CommonResponse.success(uploadResults);
        } catch (Exception e) {
            log.error("使用Map方式上传文件到知识库数据集失败", e);
            return CommonResponse.error("文件上传失败: " + e.getMessage());
        }
    }
    
    /**
     * 使用Map方式批量上传文件（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param fileMap 文件Map，键为文件名，值为文件内容字节数组
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadFilesByMapWithProgress(String datasetOutId, Map<String, byte[]> fileMap, Long createUserId) {
        try {
            if (fileMap == null || fileMap.isEmpty()) {
                return CommonResponse.error("文件映射不能为空");
            }

            log.info("使用Map方式上传文件（带进度监听），数据集ID: {}，文件数: {}", datasetOutId, fileMap.size());

            // 调用RagFlow客户端上传文件Map，带进度监听
            DocumentManagementResponse response = documentManagementClient.uploadByteArrayMap(
                    datasetOutId,
                    fileMap,
                    progress -> {
                        log.info("文件上传进度: {}%", Math.round(progress.getRate() * 100));
                    });

            // 如果上传失败，返回错误信息
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }

            // 处理上传响应
            processUploadResponse(datasetOutId, response, fileMap.keySet(), createUserId);

            // 转换响应数据并直接返回
            List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                    response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
            
            return CommonResponse.success(uploadResults);
        } catch (Exception e) {
            log.error("使用Map方式上传文件到知识库数据集失败（带进度监听）", e);
            return CommonResponse.error("文件上传失败: " + e.getMessage());
        }
    }
    
    /**
     * 使用Map方式批量上传输入流
     * @param datasetOutId 数据集外部ID
     * @param streamMap 输入流Map，键为文件名，值为文件输入流
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadStreamsByMap(String datasetOutId, Map<String, InputStream> streamMap, Long createUserId) {
        try {
            if (streamMap == null || streamMap.isEmpty()) {
                return CommonResponse.error("输入流Map不能为空");
            }
            
            log.info("使用Map方式上传输入流，数据集ID: {}，文件数: {}", datasetOutId, streamMap.size());
            
            try {
                // 调用RagFlow客户端批量上传输入流
                DocumentManagementResponse response = documentManagementClient.uploadInputStreamMap(
                        datasetOutId, 
                        streamMap);
                
                // 如果上传失败，返回错误信息
                if (!response.isSuccess()) {
                    log.error("Map方式上传输入流失败: {}", response.getMessage());
                    return CommonResponse.error(response.getMessage());
                }
                
                // 保存上传记录
                processUploadResponse(datasetOutId, response, streamMap.keySet(), createUserId);
                
                // 转换响应数据并直接返回
                List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                        response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
                
                return CommonResponse.success(uploadResults);
            } finally {
                // 关闭所有输入流
                for (InputStream stream : streamMap.values()) {
                    try {
                        if (stream != null) {
                            stream.close();
                        }
                    } catch (IOException e) {
                        log.warn("关闭输入流失败", e);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Map方式上传输入流失败", e);
            return CommonResponse.error("上传文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 使用Map方式批量上传输入流（带进度监听）
     * @param datasetOutId 数据集外部ID
     * @param streamMap 输入流Map，键为文件名，值为文件输入流
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadStreamsByMapWithProgress(String datasetOutId, Map<String, InputStream> streamMap, Long createUserId) {
        try {
            if (streamMap == null || streamMap.isEmpty()) {
                return CommonResponse.error("输入流Map不能为空");
            }
            
            log.info("使用Map方式上传输入流(带进度)，数据集ID: {}，文件数: {}", datasetOutId, streamMap.size());
            
            try {
                // 调用RagFlow客户端批量上传输入流（带进度监听）
                DocumentManagementResponse response = documentManagementClient.uploadInputStreamMap(
                        datasetOutId, 
                        streamMap,
                        progress -> {
                            log.info("输入流批量上传进度: {}%", Math.round(progress.getRate() * 100));
                        });
                
                // 如果上传失败，返回错误信息
                if (!response.isSuccess()) {
                    log.error("Map方式上传输入流失败: {}", response.getMessage());
                    return CommonResponse.error(response.getMessage());
                }
                
                // 保存上传记录
                processUploadResponse(datasetOutId, response, streamMap.keySet(), createUserId);
                
                // 转换响应数据并直接返回
                List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                        response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
                
                return CommonResponse.success(uploadResults);
            } finally {
                // 关闭所有输入流
                for (InputStream stream : streamMap.values()) {
                    try {
                        if (stream != null) {
                            stream.close();
                        }
                    } catch (IOException e) {
                        log.warn("关闭输入流失败", e);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Map方式上传输入流失败", e);
            return CommonResponse.error("上传文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 处理上传响应并保存文件记录
     * @param datasetOutId 数据集外部ID
     * @param response 上传响应
     * @param fileNames 文件名集合
     * @param createUserId 创建用户ID
     */
    private void processUploadResponse(String datasetOutId, DocumentManagementResponse response, 
                                      Iterable<String> fileNames, Long createUserId) {
        if (response.getData() != null) {
            // 响应数据可能有多种形式
            if (response.getData() instanceof Map) {
                Map<?, ?> dataMap = (Map<?, ?>) response.getData();
                
                // 如果响应中包含fileIds字段
                if (dataMap.containsKey("fileIds") && dataMap.get("fileIds") instanceof List) {
                    List<?> fileIds = (List<?>) dataMap.get("fileIds");
                    List<String> fileNameList = new ArrayList<>();
                    
                    // 将文件名集合转为列表，便于按索引访问
                    for (String fileName : fileNames) {
                        fileNameList.add(fileName);
                    }
                    
                    // 保存每个文件的记录
                    for (int i = 0; i < fileIds.size() && i < fileNameList.size(); i++) {
                        String fileId = String.valueOf(fileIds.get(i));
                        String fileName = fileNameList.get(i);
                        saveUploadRecord(datasetOutId, fileName, fileId, createUserId, RagDatasetFileTypeEnum.USER);
                    }
                }
            } else if (response.getData() instanceof List) {
                // 如果响应数据是列表形式
                List<?> dataList = (List<?>) response.getData();
                List<String> fileNameList = new ArrayList<>();
                
                // 将文件名集合转为列表，便于按索引访问
                for (String fileName : fileNames) {
                    fileNameList.add(fileName);
                }
                
                // 保存每个文件的记录
                for (int i = 0; i < dataList.size() && i < fileNameList.size(); i++) {
                    Object data = dataList.get(i);
                    if (data instanceof Map) {
                        Map<?, ?> map = (Map<?, ?>) data;
                        String fileOutId = map.get("id") != null ? map.get("id").toString() : null;
                        
                        if (fileOutId != null) {
                            saveUploadRecord(datasetOutId, fileNameList.get(i), fileOutId, createUserId, RagDatasetFileTypeEnum.USER);
                        }
                    }
                }
            }
        }
    }

    /**
     * 创建默认临时文件
     * @param fileName 文件名
     * @param content 文件内容
     * @return 临时文件结果，包含临时文件和临时目录
     * @throws IOException IO异常
     */
    private TempFileResult createDefaultTempFile(String fileName, String content) throws IOException {
        // 创建临时目录（添加UUID确保唯一性）
        String tempDirName = "ragflow-upload-" + UUID.randomUUID().toString();
        Path tempDir = Files.createTempDirectory(tempDirName);
        
        // 创建临时文件
        Path tempFilePath = Paths.get(tempDir.toString(), fileName);
        File tempFile = tempFilePath.toFile();
        
        // 将内容写入临时文件
        Files.write(tempFilePath, content.getBytes());
        
        return new TempFileResult(tempFile, tempDir);
    }

    /**
     * 上传一个默认的文本文件（名为"默认文件.txt"）
     * 仅需要传入数据集外部ID，内部会自动创建并上传文件
     * 
     * @param datasetOutId 数据集外部ID
     * @return 上传响应
     */
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadDefaultTextFile(String datasetOutId) {
        try {
            // 创建默认文件内容
            String defaultContent = "default file";      // 必须有内容，不然不会分块，不分块无法绑定给助手
            String fileName = "默认文件，勿删除.txt";
            
            // 创建临时文件
            TempFileResult tempResult = createDefaultTempFile(fileName, defaultContent);
            List<File> tempFiles = new ArrayList<>();
            tempFiles.add(tempResult.getTempFile());
            
            try {
                // 调用RagFlow客户端上传文件
                DocumentManagementResponse response = documentManagementClient.uploadDocuments(
                        datasetOutId, 
                        tempFiles);
                
                // 如果上传失败，返回错误信息
                if (!response.isSuccess()) {
                    return CommonResponse.error(response.getMessage());
                }
                
                // 保存上传记录
                if (response.getData() != null && response.getData() instanceof List) {
                    List<?> dataList = (List<?>) response.getData();
                    if (!dataList.isEmpty()) {
                        Object data = dataList.get(0);
                        if (data instanceof Map) {
                            Map<?, ?> map = (Map<?, ?>) data;
                            String fileOutId = map.get("id") != null ? map.get("id").toString() : null;
                            if (fileOutId != null) {
                                // 使用系统默认账号ID作为创建用户ID
                                Long systemUserId = 1L; // 系统默认账号ID，可根据实际情况调整
                                saveUploadRecord(datasetOutId, fileName, fileOutId, systemUserId, RagDatasetFileTypeEnum.DEFAULT);
                                log.info("保存默认文件上传记录成功，datasetOutId: {}, fileName: {}, fileOutId: {}", 
                                        datasetOutId, fileName, fileOutId);
                            }
                        }
                    }
                }
                
                // 转换响应数据并直接返回
                List<DocumentManagementResponse.UploadDocumentResponseData> uploadResults = 
                        response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
                
                return CommonResponse.success(uploadResults);
            } finally {
                // 删除临时文件和目录
                deleteTempFileAndDir(tempResult);
            }
        } catch (Exception e) {
            log.error("上传默认文件到知识库数据集失败", e);
            return CommonResponse.error("上传默认文件失败: " + e.getMessage());
        }
    }

    /**
     * 获取本地文档列表并与远程数据合并
     * @param datasetOutId 数据集外部ID
     * @param keywords 关键词搜索
     * @param page 页码
     * @param pageSize 每页大小
     * @return 文档列表（本地+远程合并数据）
     */
    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<BRagDatasetFilePageVo> localListDocuments(
            String datasetOutId, String keywords, Integer page, Integer pageSize) {
        log.info("获取本地文档列表，datasetOutId: {}, keywords: {}, page: {}, pageSize: {}", 
                datasetOutId, keywords, page, pageSize);
        
        // 创建查询参数Map
        Map<String, Object> queryParams = new HashMap<>();
        // 设置分页和搜索参数
        if (keywords != null && !keywords.isEmpty()) {
            queryParams.put("keywords", keywords);
        }
        queryParams.put("page", page);
        queryParams.put("page_size", pageSize);
                
        // 先查询远程数据
        DocumentManagementResponse response = documentManagementClient.listDocuments(datasetOutId, queryParams);
        
        // 初始化远程文档列表
        List<DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo> remoteDocs = new ArrayList<>();
        long total = 0;
        
        // 处理远程API响应
        if (response.isSuccess() && response.getData() != null) {
            try {
                // 解析响应数据
                DocumentManagementResponse.ListDocumentsResponseData responseData;
                if (response.getData() instanceof DocumentManagementResponse.ListDocumentsResponseData) {
                    responseData = (DocumentManagementResponse.ListDocumentsResponseData) response.getData();
                } else {
                    // 尝试转换
                    ObjectMapper objectMapper = new ObjectMapper();
                    objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
                    String jsonStr = objectMapper.writeValueAsString(response.getData());
                    responseData = objectMapper.readValue(jsonStr, DocumentManagementResponse.ListDocumentsResponseData.class);
                }
                
                // 获取远程文档列表
                if (responseData != null) {
                    if (responseData.getDocs() != null) {
                        remoteDocs = responseData.getDocs();
                    }
                    if (responseData.getTotal() != null) {
                        total = responseData.getTotal();
                    }
                }
                
                log.info("查询到远程文件记录 {} 条", remoteDocs.size());
            } catch (Exception e) {
                log.error("解析远程文档列表数据失败", e);
            }
        } else {
            log.warn("查询远程文档列表失败: {}", response.getMessage());
        }
        
        // 如果远程没有数据，直接返回空列表
        if (remoteDocs.isEmpty()) {
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<BRagDatasetFilePageVo> emptyPage = 
                    new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize);
            emptyPage.setTotal(0);
            return emptyPage;
        }
        
        // 提取远程文档ID列表
        List<String> remoteFileIds = remoteDocs.stream()
                .map(DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo::getId)
                .collect(java.util.stream.Collectors.toList());
                
        // 查询本地数据库中对应的文件记录
        List<BRagDatasetFile> localFiles = lambdaQuery()
                .eq(BRagDatasetFile::getDatasetOutId, datasetOutId)
                .in(BRagDatasetFile::getFileOutId, remoteFileIds)
                .ne(BRagDatasetFile::getType, RagDatasetFileTypeEnum.DEFAULT) // 排除DEFAULT类型的记录
                .list();
                
        log.info("查询到本地文件记录 {} 条（已排除DEFAULT类型）", localFiles.size());
        
        // 构建本地文件记录Map（fileOutId -> BRagDatasetFile）
        Map<String, BRagDatasetFile> localFilesMap = new HashMap<>();
        for (BRagDatasetFile localFile : localFiles) {
            localFilesMap.put(localFile.getFileOutId(), localFile);
        }
        
        // 创建返回结果
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<BRagDatasetFilePageVo> resultPage = 
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize);
        
        // 设置分页信息
        resultPage.setTotal(total);
        resultPage.setCurrent(page);
        resultPage.setSize(pageSize);
        
        // 合并远程和本地数据
        List<BRagDatasetFilePageVo> mergedRecords = new ArrayList<>();
        for (DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo remoteDoc : remoteDocs) {
            // 获取本地文件记录
            BRagDatasetFile localFile = localFilesMap.get(remoteDoc.getId());

            if(Objects.isNull(localFile)){
                continue;
            }

            if(RagDatasetFileTypeEnum.DEFAULT.equals(localFile.getType())){
                continue;
            }

            // 创建合并对象
            BRagDatasetFilePageVo mergedItem = new BRagDatasetFilePageVo(
                    localFile != null ? localFile.getCreateUserId() : null,
                    localFile != null ? localFile.getCreateTime() : null,
                    localFile != null ? localFile.getUpdateUserId() : null,
                    localFile != null ? localFile.getUpdateTime() : null,
                    localFile != null ? localFile.getType() : RagDatasetFileTypeEnum.USER
            );
            
            // 复制远程信息到合并对象
            mergedItem.setId(remoteDoc.getId());
            mergedItem.setName(remoteDoc.getName());
            mergedItem.setType(remoteDoc.getType());
            mergedItem.setSize(remoteDoc.getSize());
            mergedItem.setLocation(remoteDoc.getLocation());
            mergedItem.setThumbnail(remoteDoc.getThumbnail());
            mergedItem.setKnowledgebase_id(remoteDoc.getKnowledgebase_id());
            mergedItem.setCreated_by(remoteDoc.getCreated_by());
            mergedItem.setChunk_method(remoteDoc.getChunk_method());
            mergedItem.setRun(remoteDoc.getRun());
            mergedItem.setParser_config(remoteDoc.getParser_config());
            mergedItem.setChunk_count(remoteDoc.getChunk_count());
            mergedItem.setToken_count(remoteDoc.getToken_count());
            mergedItem.setProcess_begin_at(remoteDoc.getProcess_begin_at());
            mergedItem.setProcess_duation(remoteDoc.getProcess_duation());
            mergedItem.setProgress(remoteDoc.getProgress());
            mergedItem.setProgress_msg(remoteDoc.getProgress_msg());
            mergedItem.setSource_type(remoteDoc.getSource_type());
            mergedItem.setStatus(remoteDoc.getStatus());
            mergedItem.setCreate_time(remoteDoc.getCreate_time());
            mergedItem.setCreate_date(remoteDoc.getCreate_date());
            mergedItem.setUpdate_time(remoteDoc.getUpdate_time());
            mergedItem.setUpdate_date(remoteDoc.getUpdate_date());
            
            mergedRecords.add(mergedItem);
        }
        
        // 设置合并后的记录
        resultPage.setRecords(mergedRecords);
        
        return resultPage;
    }
    
    /**
     * 下载文档
     * @param datasetOutId 数据集外部ID
     * @param fileOutId 文件外部ID
     * @return 文件字节数组
     */
    @Override
    public byte[] downloadDocument(String datasetOutId, String fileOutId) {
        try {
            if (datasetOutId == null || datasetOutId.isEmpty()) {
                throw new InvalidParamException("数据集ID不能为空");
            }
            
            if (fileOutId == null || fileOutId.isEmpty()) {
                throw new InvalidParamException("文件ID不能为空");
            }
            
            log.info("下载文档，数据集ID: {}, 文件ID: {}", datasetOutId, fileOutId);
            
            // 调用客户端下载文档
            byte[] fileData = documentManagementClient.downloadDocument(datasetOutId, fileOutId);
            
            if (fileData == null || fileData.length == 0) {
                log.warn("下载文件内容为空，数据集ID: {}, 文件ID: {}", datasetOutId, fileOutId);
            } else {
                log.info("文件下载成功，数据集ID: {}, 文件ID: {}, 文件大小: {} 字节", 
                        datasetOutId, fileOutId, fileData.length);
            }
            
            return fileData;
        } catch (Exception e) {
            log.error("下载文档失败", e);
            throw new InvalidParamException("下载文档失败: " + e.getMessage());
        }
    }

    /**
     * 外部文档id反查外部datasetId
     */
    @Override
    public CommonResponse<String> getDatasetOutIdByFileOutId(String fileOutId) {
        if (fileOutId == null || fileOutId.isEmpty()) {
            throw new InvalidParamException("文件ID不能为空");
        }

        log.info("根据文件ID查询数据集ID，文件ID: {}", fileOutId);

        // 查询数据库
        BRagDatasetFile file = this.lambdaQuery()
                .eq(BRagDatasetFile::getFileOutId, fileOutId).one();
        if (file != null && file.getDatasetOutId() != null && !file.getDatasetOutId().isEmpty()) {
            log.info("根据文件ID查询数据集ID成功，文件ID: {}, 数据集ID: {}", fileOutId, file.getDatasetOutId());
            return CommonResponse.success(file.getDatasetOutId());
        } else {
            log.warn("根据文件ID查询数据集ID失败，文件ID: {}", fileOutId);
            return CommonResponse.error("根据文件ID查询数据集ID失败");
        }
    }

    /**
     * 更新文档名称
     * @param datasetOutId 知识库外部ID
     * @param fileOutId 文件外部ID
     * @param name 新的文件名称
     * @return 更新结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> updateDocumentName(String datasetOutId, String fileOutId, String name) {
        try {
            // 参数校验
            if (datasetOutId == null || datasetOutId.trim().isEmpty()) {
                return CommonResponse.error("数据集ID不能为空");
            }
            
            if (fileOutId == null || fileOutId.trim().isEmpty()) {
                return CommonResponse.error("文件ID不能为空");
            }
            
            if (name == null || name.trim().isEmpty()) {
                return CommonResponse.error("文件名称不能为空");
            }
            
            // 首先更新本地数据库中的文件名称
            BRagDatasetFile fileRecord = lambdaQuery()
                    .eq(BRagDatasetFile::getFileOutId, fileOutId)
                    .one();
            
            if (fileRecord != null) {
                fileRecord.setFileName(name);
                boolean updateResult = updateById(fileRecord);
                if (!updateResult) {
                    log.error("更新本地数据库中文件名称失败, fileOutId: {}, 新名称: {}", fileOutId, name);
                    throw new InvalidParamException("更新本地数据库中文件名称失败");
                }
                log.info("成功更新本地数据库中文件名称, fileOutId: {}, 新名称: {}", fileOutId, name);
            } else {
                log.warn("本地数据库中未找到文件记录, fileOutId: {}", fileOutId);
                return CommonResponse.error("本地数据库中未找到文件记录");
            }
            
            // 创建更新请求
            DocumentManagementRequest.UpdateDocumentRequest request = new DocumentManagementRequest.UpdateDocumentRequest();
            request.setName(name);
            
            // 调用API更新文档名称
            DocumentManagementResponse response = documentManagementClient.updateDocument(datasetOutId, fileOutId, request);
            
            if (!response.isSuccess()) {
                log.error("更新文档名称失败: {}", response.getMessage());
                throw new RuntimeException("更新文档名称失败: " + response.getMessage());
            }
            
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("更新文档名称失败", e);
            throw e; // 重新抛出异常以触发事务回滚
        }
    }
}
