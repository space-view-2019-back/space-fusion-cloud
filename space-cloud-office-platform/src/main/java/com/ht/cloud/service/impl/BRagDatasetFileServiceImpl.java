package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dtflys.forest.callback.OnProgress;
import com.ht.cloud.dao.mapper.BRagDatasetFileMapper;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    public DocumentManagementResponse uploadFile(Long datasetId, MultipartFile file, Long createUserId) {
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

            // 保存上传记录
            saveUploadRecord(datasetId, datasetOutId, fileName, response, createUserId);
            
            return response;
        } catch (Exception e) {
            log.error("上传文件到知识库数据集失败", e);
            throw new RuntimeException("上传文件失败: " + e.getMessage(), e);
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
    public DocumentManagementResponse uploadFileWithProgress(Long datasetId, MultipartFile file, Long createUserId) {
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
                
                // 保存上传记录
                saveUploadRecord(datasetId, datasetOutId, fileName, response, createUserId);
                
                return response;
            } finally {
                // 删除临时文件和目录
                deleteTempFileAndDir(tempResult);
            }
        } catch (Exception e) {
            log.error("上传文件到知识库数据集失败", e);
            throw new RuntimeException("上传文件失败: " + e.getMessage(), e);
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
    public List<DocumentManagementResponse> uploadMultipleFiles(Long datasetId, MultipartFile[] files, Long createUserId) {
        try {
            // 获取外部数据集ID
            String datasetOutId = getDatasetOutId(datasetId);
            
            List<DocumentManagementResponse> responses = new ArrayList<>();
            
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
                    
                    // 保存上传记录
                    saveUploadRecord(datasetId, datasetOutId, fileName, response, createUserId);
                    
                    responses.add(response);
                }
            }
            
            return responses;
        } catch (Exception e) {
            log.error("上传多个文件到知识库数据集失败", e);
            throw new RuntimeException("上传多个文件失败: " + e.getMessage(), e);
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
    public DocumentManagementResponse uploadMultipleFilesBatch(Long datasetId, MultipartFile[] files, Long createUserId) {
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
                // 在单个请求中上传所有文件流
                DocumentManagementResponse response = documentManagementClient.uploadInputStreams(
                        datasetOutId, 
                        inputStreams, 
                        fileNames);
                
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
                
                return response;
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
            throw new RuntimeException("批量上传多个文件失败: " + e.getMessage(), e);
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
    public DocumentManagementResponse uploadMultipleFilesBatchWithProgress(Long datasetId, MultipartFile[] files, Long createUserId) {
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
                
                return response;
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
            throw new RuntimeException("批量上传多个文件失败: " + e.getMessage(), e);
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
    public DocumentManagementResponse uploadMultipleFilesLegacy(Long datasetId, MultipartFile[] files, Long createUserId) {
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
                
                return response;
            } finally {
                // 删除所有临时文件和目录
                for (TempFileResult tempResult : tempResults) {
                    deleteTempFileAndDir(tempResult);
                }
            }
        } catch (Exception e) {
            log.error("上传多个文件到知识库数据集失败", e);
            throw new RuntimeException("上传多个文件失败: " + e.getMessage(), e);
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
}
