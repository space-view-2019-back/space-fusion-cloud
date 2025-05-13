package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dtflys.forest.callback.OnProgress;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.dao.mapper.BRagDatasetFileMapper;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementRequest;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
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
     * @param datasetId 数据集ID（内部ID）
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<?> uploadFile(Long datasetId, MultipartFile file, Long createUserId) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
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
            saveUploadRecord(datasetId, datasetOutId, fileName, response, createUserId);
            
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("上传文件到知识库数据集失败", e);
            return CommonResponse.error("上传文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 上传单个文件（带进度监听）
     * @param datasetId 数据集ID（内部ID）
     * @param file 上传的文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<?> uploadFileWithProgress(Long datasetId, MultipartFile file, Long createUserId) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
            // 创建临时文件
            TempFileResult tempResult = createTempFile(file);
            String fileName = file.getOriginalFilename();
            
            try {
                // 调用RagFlow客户端上传文件，带进度监听
                DocumentManagementResponse response = documentManagementClient.uploadDocument(
                        datasetOutId, 
                        tempResult.getTempFile(), 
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
                saveUploadRecord(datasetId, datasetOutId, fileName, response, createUserId);
                
                return CommonResponse.success();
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
     * @param datasetId 数据集ID（内部ID）
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应列表
     */
    @Override
    public CommonResponse<?> uploadMultipleFiles(Long datasetId, MultipartFile[] files, Long createUserId) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
            List<DocumentManagementResponse> responses = new ArrayList<>();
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
                        saveUploadRecord(datasetId, datasetOutId, fileName, response, createUserId);
                        successCount++;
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
                return CommonResponse.success();
            } else if (successCount > 0) {
                return CommonResponse.success("部分文件上传成功: " + successCount + "/" + files.length + " 成功上传");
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
     * @param datasetId 数据集ID（内部ID）
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<?> uploadMultipleFilesBatch(Long datasetId, MultipartFile[] files, Long createUserId) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
            List<InputStream> inputStreams = new ArrayList<>();
            List<String> fileNames = new ArrayList<>();
            
            // 收集所有文件的输入流和文件名
            for (MultipartFile file : files) {
                String fileName = file.getOriginalFilename();
                if (fileName == null || fileName.isEmpty()) {
                    fileName = "unknown_file_" + inputStreams.size();
                }
                
                inputStreams.add(file.getInputStream());
                fileNames.add(fileName);
            }
            
            try {
                // 调用RagFlow客户端批量上传多个文件
                DocumentManagementResponse response = documentManagementClient.uploadInputStreams(
                        datasetOutId, 
                        inputStreams, 
                        fileNames);

                // 如果上传失败，返回错误信息
                if (!response.isSuccess()) {
                    return CommonResponse.error(response.getMessage());
                }
                
                // 保存上传记录（每个文件一条）
                if (response.getData() != null && response.getData() instanceof Map) {
                    Map<String, Object> responseData = (Map<String, Object>) response.getData();
                    
                    // 文件ID列表
                    List<Object> fileIds = (List<Object>) responseData.getOrDefault("fileIds", Collections.emptyList());
                    
                    // 如果文件ID列表和文件名列表长度相同，保存每个文件的记录
                    if (fileIds.size() == fileNames.size()) {
                        for (int i = 0; i < fileIds.size(); i++) {
                            String fileId = String.valueOf(fileIds.get(i));
                            String fileName = fileNames.get(i);
                            saveUploadRecord(datasetId, datasetOutId, fileName, fileId, createUserId);
                        }
                    }
                }
                
                return CommonResponse.success();
            } finally {
                // 关闭所有输入流
                for (InputStream inputStream : inputStreams) {
                    try {
                        inputStream.close();
                    } catch (IOException e) {
                        log.warn("关闭输入流失败", e);
                    }
                }
            }
        } catch (Exception e) {
            log.error("批量上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("批量上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 批量上传多个文件（带进度监听）
     * @param datasetId 数据集ID（内部ID）
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<?> uploadMultipleFilesBatchWithProgress(Long datasetId, MultipartFile[] files, Long createUserId) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
            List<InputStream> inputStreams = new ArrayList<>();
            List<String> fileNames = new ArrayList<>();
            
            // 收集所有文件的输入流和文件名
            for (MultipartFile file : files) {
                String fileName = file.getOriginalFilename();
                if (fileName == null || fileName.isEmpty()) {
                    fileName = "unknown_file_" + inputStreams.size();
                }
                
                inputStreams.add(file.getInputStream());
                fileNames.add(fileName);
            }
            
            try {
                // 在单个请求中上传所有文件流，并监听进度
                DocumentManagementResponse response = documentManagementClient.uploadInputStreams(
                        datasetOutId, 
                        inputStreams, 
                        fileNames,
                        progress -> {
                            log.info("批量上传进度: {}%", 
                                    Math.round(progress.getRate() * 100));
                        });
                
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
                            saveUploadRecord(datasetId, datasetOutId, fileNames.get(i), fileOutId, createUserId);
                        }
                    }
                }
                
                return CommonResponse.success();
            } finally {
                // 确保所有流都被关闭
                for (InputStream inputStream : inputStreams) {
                    try {
                        inputStream.close();
                    } catch (IOException e) {
                        log.warn("关闭输入流失败", e);
                    }
                }
            }
        } catch (Exception e) {
            log.error("批量上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("批量上传多个文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 使用传统方式上传多个文件（使用临时文件）
     * @param datasetId 数据集ID（内部ID）
     * @param files 多个文件
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<?> uploadMultipleFilesLegacy(Long datasetId, MultipartFile[] files, Long createUserId) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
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
                            saveUploadRecord(datasetId, datasetOutId, fileNames.get(i), fileOutId, createUserId);
                        }
                    }
                }
                
                return CommonResponse.success();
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
     * 获取外部数据集ID
     * @param datasetId 内部数据集ID
     * @return 外部数据集ID
     */
    private String getDatasetOutId(Long datasetId) {
        // 查询数据集信息
        BRagDataset ragDataset = ragDatasetService.getById(datasetId);
        if (ragDataset == null) {
            throw new InvalidParamException("未找到指定的数据集：" + datasetId);
        }
        
        // 获取外部ID
        String datasetOutId = ragDataset.getDatasetOutId();
        if (datasetOutId == null || datasetOutId.trim().isEmpty()) {
            throw new InvalidParamException("数据集外部ID为空，请检查数据集配置");
        }
        
        return datasetOutId;
    }
    
    /**
     * 保存上传记录
     * @param datasetId 内部数据集ID
     * @param datasetOutId 外部数据集ID
     * @param fileName 文件名
     * @param response 上传响应
     * @param createUserId 创建用户ID
     */
    private void saveUploadRecord(Long datasetId, String datasetOutId, String fileName, DocumentManagementResponse response, Long createUserId) {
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
                    saveUploadRecord(datasetId, datasetOutId, fileName, fileOutId, createUserId);
                }
            }
        } catch (Exception e) {
            log.error("保存上传记录失败", e);
        }
    }
    
    /**
     * 保存上传记录
     * @param datasetId 内部数据集ID
     * @param datasetOutId 外部数据集ID
     * @param fileName 文件名
     * @param fileOutId 外部文件ID
     * @param createUserId 创建用户ID
     */
    private void saveUploadRecord(Long datasetId, String datasetOutId, String fileName, String fileOutId, Long createUserId) {
        if (fileOutId == null) {
            return;
        }
        
        BRagDatasetFile record = new BRagDatasetFile();
        record.setDatasetOutId(datasetOutId);
        record.setFileName(fileName);
        record.setFileOutId(fileOutId);
        record.setCreateUserId(createUserId);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateUserId(createUserId);
        record.setUpdateTime(LocalDateTime.now());
        
        // 保存记录
        boolean success = save(record);
        
        if (success) {
            try {
                // 调用增加文件数量的方法
                ragDatasetService.decrFileNum(datasetId, 1);
                log.info("增加数据集[{}]文件数成功", datasetId);
            } catch (Exception e) {
                log.error("增加数据集文件数量失败", e);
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
            if (datasetOutId == null || datasetOutId.isEmpty()) {
                return CommonResponse.error("数据集外部ID不能为空");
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
     * 解析单个文档（旧方法，保留向后兼容）
     * @param fileId 文件ID（内部ID）
     * @param userId 用户ID
     * @return 解析响应
     */
    @Override
    public CommonResponse<?> parseDocument(Long fileId, Long userId) {
        try {
            // 查询文件记录
            BRagDatasetFile fileRecord = getById(fileId);
            if (fileRecord == null) {
                throw new InvalidParamException("未找到文件记录: " + fileId);
            }
            
            // 获取数据集外部ID和文件外部ID
            String datasetOutId = fileRecord.getDatasetOutId();
            String fileOutId = fileRecord.getFileOutId();
            
            if (datasetOutId == null || datasetOutId.isEmpty() || fileOutId == null || fileOutId.isEmpty()) {
                throw new InvalidParamException("文件记录缺少外部ID信息");
            }
            
            // 调用批量处理方法
            return parseDocuments(datasetOutId, Collections.singletonList(fileOutId), userId);
        } catch (Exception e) {
            log.error("解析文档失败", e);
            return CommonResponse.error("解析文档失败: " + e.getMessage());
        }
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
            if (datasetOutId == null || datasetOutId.isEmpty()) {
                return CommonResponse.error("数据集外部ID不能为空");
            }
            
            if (fileOutIds == null || fileOutIds.isEmpty()) {
                return CommonResponse.error("文件ID列表不能为空");
            }
            
            // 构建停止解析请求
            DocumentManagementRequest.StopParsingDocumentsRequest request = new DocumentManagementRequest.StopParsingDocumentsRequest();
            request.setDocument_ids(fileOutIds);
            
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
     * 停止解析单个文档（旧方法，保留向后兼容）
     * @param fileId 文件ID（内部ID）
     * @param userId 用户ID
     * @return 停止解析响应
     */
    @Override
    public CommonResponse<?> stopParseDocument(Long fileId, Long userId) {
        try {
            // 查询文件记录
            BRagDatasetFile fileRecord = getById(fileId);
            if (fileRecord == null) {
                throw new InvalidParamException("未找到文件记录: " + fileId);
            }
            
            // 获取数据集外部ID和文件外部ID
            String datasetOutId = fileRecord.getDatasetOutId();
            String fileOutId = fileRecord.getFileOutId();
            
            if (datasetOutId == null || datasetOutId.isEmpty() || fileOutId == null || fileOutId.isEmpty()) {
                throw new InvalidParamException("文件记录缺少外部ID信息");
            }
            
            // 调用批量处理方法
            return stopParseDocuments(datasetOutId, Collections.singletonList(fileOutId), userId);
        } catch (Exception e) {
            log.error("停止解析文档失败", e);
            return CommonResponse.error("停止解析文档失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除文档（支持多文件）
     * @param datasetId 数据集ID（内部ID）
     * @param fileOutIds 文件外部ID列表
     * @param userId 用户ID
     * @return 删除响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteDocuments(Long datasetId, List<String> fileOutIds, Long userId) {
        try {
            if (datasetId == null) {
                return CommonResponse.error("数据集ID不能为空");
            }
            
            if (fileOutIds == null || fileOutIds.isEmpty()) {
                return CommonResponse.error("文件ID列表不能为空");
            }
            
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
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
                
                // 批量删除文件记录
                boolean removed = removeByIds(files.stream().map(BRagDatasetFile::getId).toList());
                if (!removed) {
                    log.warn("删除部分本地文件记录失败");
                }
                
                // 减少数据集文件计数
                try {
                    // 文件数减去记录数
                    ragDatasetService.decrFileNum(datasetId, -files.size());
                    log.info("减少数据集[{}]文件数成功: {}", datasetId, files.size());
                } catch (Exception e) {
                    log.error("减少数据集文件数量失败", e);
                }
            } else {
                log.warn("未找到本地文件记录，只删除远程文档: {}", fileOutIds);
            }
            
            // 然后调用客户端删除远程文档
            log.info("删除远程文档，数据集ID: {}, 文件ID列表: {}", datasetOutId, fileOutIds);
            DocumentManagementResponse response = documentManagementClient.deleteDocuments(datasetOutId, request);
            
            // 如果删除失败则返回错误
            if (!response.isSuccess()) {
                return CommonResponse.error("删除远程文档失败: " + response.getMessage());
            }

            return CommonResponse.success();
        } catch (Exception e) {
            log.error("删除文档失败", e);
            return CommonResponse.error("删除文档失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取文档列表
     * @param datasetId 数据集ID（内部ID）
     * @param keywords 搜索关键词
     * @param page 当前页码
     * @param pageSize 每页大小
     * @param queryParams 其他查询参数
     * @return 文档列表
     */
    @Override
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(Long datasetId, String keywords, Integer page, Integer pageSize, Map<String, Object> queryParams) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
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
     * @param datasetId 数据集ID（内部ID）
     * @param queryParams 查询参数
     * @return 文档列表
     */
    @Override
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocuments(Long datasetId, Map<String, Object> queryParams) {
        return listDocuments(datasetId, null, null, null, queryParams);
    }

    /**
     * 删除单个文档（旧方法，保留向后兼容）
     * @param fileId 文件ID（内部ID）
     * @param userId 用户ID
     * @return 删除响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteDocument(Long fileId, Long userId) {
        try {
            // 查询文件记录
            BRagDatasetFile fileRecord = getById(fileId);
            if (fileRecord == null) {
                throw new InvalidParamException("未找到文件记录: " + fileId);
            }
            
            // 获取数据集外部ID和文件外部ID
            String datasetOutId = fileRecord.getDatasetOutId();
            String fileOutId = fileRecord.getFileOutId();
            
            if (datasetOutId == null || datasetOutId.isEmpty() || fileOutId == null || fileOutId.isEmpty()) {
                throw new InvalidParamException("文件记录缺少外部ID信息");
            }
            
            // 查找数据集内部ID
            Long datasetId = null;
            try {
                // 通过datasetOutId查询数据集内部ID
                BRagDataset dataset = ragDatasetService.lambdaQuery()
                        .eq(BRagDataset::getDatasetOutId, datasetOutId)
                        .one();
                if (dataset != null) {
                    datasetId = dataset.getId();
                }
            } catch (Exception e) {
                log.warn("查询数据集内部ID失败", e);
            }
            
            if (datasetId == null) {
                return CommonResponse.error("无法找到对应的数据集内部ID");
            }
            
            // 调用批量处理方法
            return deleteDocuments(datasetId, Collections.singletonList(fileOutId), userId);
        } catch (Exception e) {
            log.error("删除文档失败", e);
            return CommonResponse.error("删除文档失败: " + e.getMessage());
        }
    }
}
