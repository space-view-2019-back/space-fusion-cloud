package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dtflys.forest.callback.OnProgress;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.dao.mapper.BRagDatasetFileMapper;
import com.ht.cloud.dao.mapper.BRagFolderMapper;
import com.ht.cloud.enums.RagDatasetFileTypeEnum;
import com.ht.cloud.enums.RagDatasetInitStatusEnum;
import com.ht.cloud.enums.RagPullFileProgressStatusEnum;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementRequest;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.entity.BRagFolder;
import com.ht.cloud.model.vo.rag.BRagDatasetFilePageVo;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.ht.cloud.utils.RagFileNameUtil;
import com.ht.cloud.utils.RagFileUtil;
import com.ht.cloud.utils.ZipDecompressUtil;
import com.ht.cloud.utils.ExcelUtils;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ResponseEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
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
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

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

    @Autowired
    private BRagFolderMapper ragFolderMapper;

    @Autowired
    private BRagDatasetFileMapper ragDatasetFileMapper;


    @Autowired
    @Qualifier("statusPollingPool")
    private Executor pollingExecutor;

    // 使用ScheduledExecutorService控制轮询节奏
    private final ScheduledExecutorService scheduler = new ScheduledThreadPoolExecutor(
            // 核心线程数 = CPU核心数 × 2 (IO密集型场景)
            Runtime.getRuntime().availableProcessors() * 2,
            // 使用标准线程工厂（或自定义线程工厂）
            Executors.defaultThreadFactory(),
            // 拒绝策略：使用AbortPolicy
            new ThreadPoolExecutor.AbortPolicy() {
                @Override
                public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
                    log.warn("轮询任务被拒绝，当前队列大小: {}", e.getQueue().size());
                    super.rejectedExecution(r, e);
                }
            }
    );

    /**
     * 使用传统方式上传多个文件（使用临时文件）。
     * <p>支持 ZIP 压缩包与普通文件混合上传：
     * <ul>
     *   <li>ZIP 文件会被自动解压，解压后的子文件进入正常上传流程。</li>
     *   <li>带密码的 ZIP 压缩包会直接返回不支持的提示，不会上传任何文件。</li>
     *   <li>ZIP 中的文件名支持 GBK（Windows 默认）和 UTF-8 编码，不会出现乱码。</li>
     * </ul>
     *
     * @param datasetOutId 数据集外部ID
     * @param files        多个文件（可含 .zip）
     * @param folderId     目标文件夹ID
     * @param createUserId 创建用户ID
     * @return 上传响应
     */
    @Override
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesLegacy(String datasetOutId, MultipartFile[] files, Long folderId, Long createUserId) {
        if (Objects.isNull(folderId)) {
            folderId = 0L;
        }

        // 用于统一清理所有临时资源（普通文件临时结果 + zip 解压结果）
        List<TempFileResult> tempResults = new ArrayList<>();
        List<ZipDecompressUtil.ExtractedFile> allExtractedFiles = new ArrayList<>();

        try {
            // 校验知识库是否已初始化完毕
            BRagDataset ragDataset = ragDatasetService.lambdaQuery().eq(BRagDataset::getDatasetOutId, datasetOutId).one();
            if (Objects.isNull(ragDataset)) {
                return CommonResponse.error("知识库数据集不存在");
            }
            if (Objects.isNull(ragDataset.getInitStatus()) || ragDataset.getInitStatus() != RagDatasetInitStatusEnum.INIT_COMPLETE) {
                return CommonResponse.error("知识库数据集未初始化完毕，请稍后再试");
            }

            Long loginId = SpaceFusionStpUtil.getLoginId();
            boolean commonUser = SpaceFusionStpUtil.isCommonUser();
            ragDatasetService.validEdit(ragDataset, loginId, commonUser);

            if (Objects.isNull(files) || files.length == 0) {
                return CommonResponse.error("上传文件列表不能为空");
            }

            // ---------------------------------------------------------------
            // Step 1: 收集待校验文件名
            //   - 普通文件：直接取原始文件名
            //   - ZIP 文件：解压并取压缩包内的文件名（同时完成密码检测）
            // ---------------------------------------------------------------
            List<String> fileNameListToCheck = new ArrayList<>();
            for (MultipartFile file : files) {
                String originalName = file.getOriginalFilename();
                if (isZipFile(originalName)) {
                    // extractZip 内部若检测到加密条目会抛出 IllegalArgumentException
                    List<ZipDecompressUtil.ExtractedFile> extracted =
                            ZipDecompressUtil.extractZip(file.getInputStream(), ragDataset.getName());
                    allExtractedFiles.addAll(extracted);
                    extracted.forEach(ef -> fileNameListToCheck.add(ef.getOriginalFileName()));
                    log.info("ZIP 解压完成: {}，共 {} 个子文件", originalName, extracted.size());
                } else {
                    fileNameListToCheck.add(originalName);
                }
            }

            if (fileNameListToCheck.isEmpty()) {
                return CommonResponse.error("压缩包中没有可上传的文件");
            }

            // ---------------------------------------------------------------
            // Step 2: 校验文件类型
            // ---------------------------------------------------------------
            CommonResponse<?> checkFilesTypeResponse = RagFileUtil.checkFilesType(fileNameListToCheck);
            if (!checkFilesTypeResponse.isStatus()) {
                return CommonResponse.error(checkFilesTypeResponse.getMsg());
            }

            // ---------------------------------------------------------------
            // Step 3: 校验知识库中是否已有同名文件
            // ---------------------------------------------------------------
            List<String> fileNameListToCheckAddPrefix = fileNameListToCheck.stream()
                    .map(s -> "[" + ragDataset.getName() + "]" + s).toList();
            List<BRagDatasetFile> ragDatasetFileListExist = this.lambdaQuery()
                    .in(BRagDatasetFile::getFileName, fileNameListToCheckAddPrefix).list();
            if (CollectionUtil.isNotEmpty(ragDatasetFileListExist)) {
                List<String> fileNameList = ragDatasetFileListExist.stream()
                        .map(BRagDatasetFile::getFileName)
                        .map(s -> s.replaceFirst("\\[.*?\\]", ""))
                        .collect(Collectors.toList());
                return CommonResponse.error("当前知识库中同名文件已存在：" + String.join(",", fileNameList));
            }

            // ---------------------------------------------------------------
            // Step 4: 为普通文件创建临时文件；ZIP 解压结果已在 Step 1 中准备好
            // ---------------------------------------------------------------
            List<File> tempFiles = new ArrayList<>();
            List<String> fileNames = new ArrayList<>();

            for (MultipartFile file : files) {
                if (!isZipFile(file.getOriginalFilename())) {
                    TempFileResult tempResult = createTempFile(file, ragDataset.getName());
                    tempResults.add(tempResult);
                    tempFiles.add(tempResult.getTempFile());
                    String fileName = tempResult.getFileName();
                    fileNames.add(fileName == null || fileName.isEmpty() ? "unknown_file" : fileName);
                }
            }

            // 将 ZIP 解压出的子文件加入上传列表
            for (ZipDecompressUtil.ExtractedFile ef : allExtractedFiles) {
                tempFiles.add(ef.getTempFile());
                fileNames.add(ef.getFileName());
            }

            // ---------------------------------------------------------------
            // Step 5: 调用 RagFlow 上传并保存记录
            // ---------------------------------------------------------------
            DocumentManagementResponse response = documentManagementClient.uploadDocuments(datasetOutId, tempFiles);
            if (!response.isSuccess()) {
                return CommonResponse.error(response.getMessage());
            }

            List<DocumentManagementResponse.UploadDocumentResponseData> dataList =
                    response.getDataList(DocumentManagementResponse.UploadDocumentResponseData.class);
            if (CollectionUtil.isNotEmpty(dataList)) {
                for (int i = 0; i < dataList.size() && i < fileNames.size(); i++) {
                    DocumentManagementResponse.UploadDocumentResponseData data = dataList.get(i);
                    saveUploadRecord(datasetOutId, data.getName(), data.getId(),
                            folderId, data.getSize(), createUserId, RagDatasetFileTypeEnum.USER);
                }
            }

            return CommonResponse.success(dataList);

        } catch (IllegalArgumentException e) {
            // 带密码的 ZIP 等业务校验异常，直接透传消息，不记录堆栈
            log.warn("上传文件校验失败: {}", e.getMessage());
            return CommonResponse.error(e.getMessage());
        } catch (Exception e) {
            log.error("上传多个文件到知识库数据集失败", e);
            return CommonResponse.error("上传多个文件失败: " + e.getMessage());
        } finally {
            // 统一清理所有临时文件（普通文件 + ZIP 解压文件），无论正常还是异常均执行
            for (TempFileResult tempResult : tempResults) {
                deleteTempFileAndDir(tempResult);
            }
            for (ZipDecompressUtil.ExtractedFile ef : allExtractedFiles) {
                ZipDecompressUtil.cleanupExtractedFile(ef);
            }
        }
    }

    /** 判断文件名是否为 ZIP 压缩包（不区分大小写）。 */
    private static boolean isZipFile(String fileName) {
        return fileName != null && fileName.toLowerCase().endsWith(".zip");
    }
    
    /**
     * 临时文件结果类，包含临时文件和临时目录
     */
    private static class TempFileResult {
        private final File tempFile;
        private final Path tempDir;
        private final String fileName;
        
        public TempFileResult(File tempFile, Path tempDir, String fileName) {
            this.tempFile = tempFile;
            this.tempDir = tempDir;
            this.fileName = fileName;
        }
        
        public File getTempFile() {
            return tempFile;
        }
        
        public Path getTempDir() {
            return tempDir;
        }

        public String getFileName() {
            return fileName;
        }
    }
    
    /**
     * 创建临时文件
     * @param file MultipartFile文件
     * @return 临时文件结果，包含临时文件和临时目录
     * @throws IOException IO异常
     */
    private TempFileResult createTempFile(MultipartFile file, String datasetName) throws IOException {
        // 获取原始文件名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            originalFilename = "unknown_file";
        }

        // 创建临时目录（添加UUID确保唯一性）
        String tempDirName = "ragflow-upload-" + UUID.randomUUID().toString();
        Path tempDir = Files.createTempDirectory(tempDirName);

        originalFilename = "[" + datasetName + "]" +originalFilename;

        // 直接使用知识库名称+ - +原始文件名
        Path tempFilePath = Paths.get(tempDir.toString(), originalFilename);
        File tempFile = tempFilePath.toFile();

        // 将MultipartFile写入临时文件
        file.transferTo(tempFile);

        // 判断是否为doc文件
//        if (RagFileUtil.isDoc(originalFilename)) {
//            // 创建转换docx的临时目录
//            String tempDocxDirName = "ragflow-upload-transdoctodocx-" + UUID.randomUUID().toString();
//            Path tempDocxDir = Files.createTempDirectory(tempDocxDirName);
//            String docxFileName = tempFile.getName().replaceAll("\\.doc$", ".docx");
//            File docxFile = new File(tempDocxDirName, docxFileName);
//            // 转换doc为docx
//            libreOfficeConversionService.convertFile(tempFile,docxFile);
//            TempFileResult tempResultOrigin = new TempFileResult(tempFile, tempDir, originalFilename);
//            deleteTempFileAndDir(tempResultOrigin);
//            // 返回docx文件和docx临时目录
//            return new TempFileResult(docxFile, tempDocxDir, docxFileName);
//        }

        return new TempFileResult(tempFile, tempDir, originalFilename);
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
     * @param fileOutId 外部文件ID
     * @param createUserId 创建用户ID
     */
    private void saveUploadRecord(String datasetOutId, String fileName, String fileOutId, Long folderId, Long size, Long createUserId, RagDatasetFileTypeEnum ragDatasetFileTypeEnum) {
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
        record.setFolderId(folderId);
        record.setFileSize(size);
        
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
            // 查询是否有正在拉取进度条的文件
            List<BRagDatasetFile> ragDatasetFiles = lambdaQuery().in(BRagDatasetFile::getFileOutId, fileOutIds).list();
            List<String> pullingFileNameList =  new ArrayList<>();
            for (BRagDatasetFile ragDatasetFile : ragDatasetFiles) {
                if (RagPullFileProgressStatusEnum.PULLING.equals(ragDatasetFile.getPullProgressStatus())) {
                    pullingFileNameList.add(RagFileNameUtil.removeFirstBracketPair(ragDatasetFile.getFileName()));
                }
            }
            if (!pullingFileNameList.isEmpty()) {
                return CommonResponse.error("有文件正在解析中，请稍后再试：" + String.join(",", pullingFileNameList));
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

            List<BRagDatasetFile> bRagDatasetFileList = fileOutIds.stream().map(fileOutId -> {
                // 远程拉取解析进度条版本
                long pullVersion = IdUtil.getSnowflakeNextId();
                BRagDatasetFile ragDatasetFile = new BRagDatasetFile();
                ragDatasetFile.setPullVersion(pullVersion);
                ragDatasetFile.setPullProgressStatus(RagPullFileProgressStatusEnum.PULLING);
                ragDatasetFile.setProgress(BigDecimal.ZERO);
                ragDatasetFile.setFileOutId(fileOutId);
                return ragDatasetFile;
            }).collect(Collectors.toList());

            bRagDatasetFileList.forEach(ragDatasetFile -> {
                // 批量更新拉取状态，进度条重置
                this.lambdaUpdate().eq(BRagDatasetFile::getFileOutId, ragDatasetFile.getFileOutId())
                        .set(BRagDatasetFile::getPullProgressStatus, RagPullFileProgressStatusEnum.PULLING.getStatus())
                        .set(BRagDatasetFile::getProgress, BigDecimal.ZERO)
                        .set(BRagDatasetFile::getPullVersion, ragDatasetFile.getPullVersion())
                        .update();
            });

            // 异步开启拉取进度轮询
            bRagDatasetFileList.forEach(ragDatasetFile -> {
                pollFileStatus(datasetOutId, ragDatasetFile.getFileOutId(), ragDatasetFile.getPullVersion());
            });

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

            fileOutIds.forEach(fileOutId -> {
                this.lambdaUpdate()
                        .eq(BRagDatasetFile::getFileOutId, fileOutId)
                        .set(BRagDatasetFile::getPullProgressStatus, RagPullFileProgressStatusEnum.STOP_PARSE.getStatus())
                        .set(BRagDatasetFile::getProgress, BigDecimal.ZERO)
                        .set(BRagDatasetFile::getPullVersion, IdUtil.getSnowflakeNextId())
                        .update();
            });
            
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

            // 校验是否能编辑
            BRagDataset ragDataset = ragDatasetService.lambdaQuery()
                    .eq(BRagDataset::getDatasetOutId, datasetOutId)
                    .one();
            boolean commonUser = SpaceFusionStpUtil.isCommonUser();
            ragDatasetService.validEdit(ragDataset, userId, commonUser);


            
            // 先删除本地记录
            List<BRagDatasetFile> files = lambdaQuery()
                    .eq(BRagDatasetFile::getDatasetOutId, datasetOutId)
                    .in(BRagDatasetFile::getFileOutId, fileOutIds)
                    .list();
            
            if (!files.isEmpty()) {
                // 数量不一致 抛异常
                if (files.size() != fileOutIds.size()) {
                    throw new InvalidParamException("指定删除文件数量和实际不一致");
                }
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
                throw new InvalidParamException("文件记录均未找到");
            }


            // 异步删除远程文件
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                fileOutIds.forEach(fileOutId -> {
                    // 构建删除文档请求
                    DocumentManagementRequest.DeleteDocumentsRequest request = new DocumentManagementRequest.DeleteDocumentsRequest();
                    request.setIds(Arrays.asList(fileOutId));
                    // 然后调用客户端删除远程文档
                    log.info("删除远程文档，数据集ID: {}, 文件ID列表: {}", datasetOutId, fileOutIds);
                    DocumentManagementResponse response = documentManagementClient.deleteDocuments(datasetOutId, request);
                    // 如果删除失败则返回错误
                    if (!response.isSuccess()) {
                        log.error("删除远程文档失败: {}", response);
                        log.error("删除远程文档失败: {}", response.getMessage());
                    }
                });
            });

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
        
        return new TempFileResult(tempFile, tempDir, fileName);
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
                                saveUploadRecord(datasetOutId, fileName, fileOutId, null, null, systemUserId, RagDatasetFileTypeEnum.DEFAULT);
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
    public Page<BRagDatasetFilePageVo> localListDocuments(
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
            Page<BRagDatasetFilePageVo> emptyPage =
                    new Page<>(page, pageSize);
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
        Page<BRagDatasetFilePageVo> resultPage =
                new Page<>(page, pageSize);
        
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
                    localFile != null ? localFile.getType() : RagDatasetFileTypeEnum.USER,
                    localFile != null ? localFile.getFolderId() : 0L
            );
            
            // 复制远程信息到合并对象
            mergedItem.setId(remoteDoc.getId());
            mergedItem.setName(RagFileNameUtil.removeFirstBracketPair(remoteDoc.getName()));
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

            BRagDataset bRagDataset = ragDatasetService.lambdaQuery().eq(BRagDataset::getDatasetOutId, datasetOutId)
                    .oneOpt()
                    .orElseThrow(() -> new InvalidParamException("未找到对应知识库！！！"));

            // 首先更新本地数据库中的文件名称
            BRagDatasetFile fileRecord = lambdaQuery()
                    .eq(BRagDatasetFile::getFileOutId, fileOutId)
                    .one();

            name = "["+bRagDataset.getName()+"]"+name;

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
               throw new InvalidParamException("更新文档名称失败: " + response.getMessage());
            }
            
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("更新文档名称失败", e);
            throw e; // 重新抛出异常以触发事务回滚
        }
    }

    // 移动文件到文件夹
    public void moveFileToFolder(Long fileOutId, Long folderId) {
        BRagDatasetFile ragDatasetFile = this.lambdaQuery().eq(BRagDatasetFile::getFileOutId, fileOutId).one();
        if(Objects.isNull(ragDatasetFile)){
            throw new InvalidParamException("文件不存在");
        }
        Long fileId = ragDatasetFile.getId();

        if (folderId != 0L) {
            // 验证文件夹存在
            BRagFolder folder = ragFolderMapper.selectById(folderId);
            if (folder == null) throw new InvalidParamException("文件夹不存在");
        }

        BRagDatasetFile file = new BRagDatasetFile();
        file.setId(fileId);
        file.setFolderId(folderId);
        int update = ragDatasetFileMapper.updateById(file);
        if (update != 1) {
            throw new InvalidParamException("移动文件到文件夹失败");
        }
    }


    private void remoteFileCheck(String datasetOutId, String fileOutId) {
        Map<String, Object> queryParams =  new HashMap<>();
        queryParams.put("id", fileOutId);
        boolean isParseSuccess = false;
        while(!isParseSuccess) {
            CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsResponseDataCommonResponse = this.listDocuments(datasetOutId, queryParams);
            if (!listDocumentsResponseDataCommonResponse.isStatus()) {
                log.error("获取默认文件列表失败！fileOutId：" + fileOutId);
                return;
            }
            DocumentManagementResponse.ListDocumentsResponseData listDocumentsResponseData = listDocumentsResponseDataCommonResponse.getInfo();
            List<DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo> docs = listDocumentsResponseData.getDocs();
            // 从docs获取到fileId是DocumentInfo.id的一条
            if(CollectionUtil.isEmpty(docs)){
                log.error("获取默认文件列表失败1！请联系管理员！fileOutId：" + fileOutId);
                return;
            }
            DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo documentInfo = docs.get(0);
            // 是否成功，成功则退出循环
            Double progress = documentInfo.getProgress();
            this.lambdaUpdate().eq(BRagDatasetFile::getFileOutId, fileOutId)
                    .set(BRagDatasetFile::getProgress, new BigDecimal(progress)).update();
            if(progress.equals(Double.parseDouble("1.0"))){
                isParseSuccess = true;
            }
            // 把调用频率降下来
            try {
                Thread.sleep(3000); // 三秒一次
            } catch (InterruptedException e) {
                log.error("线程休眠异常", e);
            }
        }
    }

    // 文件状态轮询方法
    public void pollFileStatus(String datasetOutId, String fileOutId, long pullVersion) {
        // 初始延迟后开始轮询
        scheduler.schedule(() -> {
            pollingExecutor.execute(() -> {
                processFileStatus(datasetOutId, fileOutId, pullVersion, 0);
            });
        }, 1, TimeUnit.SECONDS);  // 1秒后开始第一次查询
    }

    private void processFileStatus(String datasetOutId, String fileOutId, long pullVersion, int retryCount) {
        log.info("轮询文件状态, fileOutId: {}, pullVersion: {}, retryCount: {}", fileOutId, pullVersion, retryCount);
        boolean isUserDeleteFile = false;
        boolean isNewPullVersion = false;
        try {
            // 检查文件是否被用户删除
            BRagDatasetFile ragDatasetFile = this.lambdaQuery().eq(BRagDatasetFile::getFileOutId, fileOutId).one();
            if (Objects.isNull(ragDatasetFile)) {
                isUserDeleteFile = true;
                throw new InvalidParamException("文件已被用户删除");
            }
            if (ragDatasetFile.getPullVersion() != pullVersion) {
                isNewPullVersion = true;
                throw new InvalidParamException("文件版本不一致");
            }

            // 1.查询并更新数据
            boolean isSuccess = remoteFileCheckStatus(datasetOutId, fileOutId, pullVersion);

            // 2. 检查是否完成
            if (!isSuccess) {
                // 动态计算下次轮询时间（指数退避）
                long delay = calculateNextDelay(retryCount);

                // 安排下次轮询（非阻塞方式）
                scheduler.schedule(() -> {
                    pollingExecutor.execute(() -> {
                        processFileStatus(datasetOutId, fileOutId, pullVersion ,retryCount + 1);
                    });
                }, delay, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            if(isUserDeleteFile){
                log.error("文件状态轮询异常，文件已被用户删除，fileOutId：" + fileOutId, e);
            } else if(isNewPullVersion){
                log.error("文件状态轮询结束，文件已被其他操作停止轮训，fileOutId：" + fileOutId, e);
            } else {
                // 异常处理（带重试逻辑）
                log.error("文件状态轮询异常，准备重试，fileOutId：" + fileOutId, e);
                handlePollingError(datasetOutId, fileOutId, pullVersion, 0, e);
            }
        }
    }

    // 动态延迟计算（指数退避 + 上限）
    private long calculateNextDelay(int retryCount) {
        /*long baseDelay = 3;  // 基础间隔
        long maxDelay = 60;  // 最大间隔

        long delay = baseDelay * (long) Math.pow(2, Math.min(retryCount, 5));
        return Math.min(delay, maxDelay);*/
        return 3;
    }

    // 错误处理（带重试）
    private void handlePollingError(String datasetOutId, String fileOutId, long pullVersion, int retryCount, Exception e) {
        if (retryCount < 5) {
//            long delay = 10 * (retryCount + 1); // 错误重试间隔
            long delay = 3;
            scheduler.schedule(() -> {
                pollingExecutor.execute(() -> {
                    processFileStatus(datasetOutId, fileOutId, pullVersion, retryCount + 1);
                });
            }, delay, TimeUnit.SECONDS);
        } else {
            // 超过重试次数，标记为失败
            this.lambdaUpdate().eq(BRagDatasetFile::getFileOutId, fileOutId).eq(BRagDatasetFile::getPullVersion, pullVersion)
                    .set(BRagDatasetFile::getPullProgressStatus, RagPullFileProgressStatusEnum.PULL_FAILED.getStatus())
                    .update();
        }
    }


    private boolean remoteFileCheckStatus(String datasetOutId, String fileOutId, long pullVersion) {
        Map<String, Object> queryParams =  new HashMap<>();
        queryParams.put("id", fileOutId);
        CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsResponseDataCommonResponse = this.listDocuments(datasetOutId, queryParams);
        if (!listDocumentsResponseDataCommonResponse.isStatus()) {
            log.error("获取默认文件列表失败！fileOutId：" + fileOutId);
            throw new InvalidParamException("获取默认文件列表失败！fileOutId：" + fileOutId);
        }
        DocumentManagementResponse.ListDocumentsResponseData listDocumentsResponseData = listDocumentsResponseDataCommonResponse.getInfo();
        List<DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo> docs = listDocumentsResponseData.getDocs();
        // 从docs获取到fileId是DocumentInfo.id的一条
        if(CollectionUtil.isEmpty(docs)){
            log.error("获取默认文件列表失败1！请联系管理员！fileOutId：" + fileOutId);
            throw new InvalidParamException("获取默认文件列表失败1！请联系管理员！fileOutId：" + fileOutId);
        }
        DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo documentInfo = docs.get(0);
        // 是否成功，成功则退出循环
        Double progress = documentInfo.getProgress();

        // 1是解析成功并完成，-1是解析失败（解析失败也是拉取成功）
        if(progress.equals(Double.parseDouble("1.0")) || progress.equals(Double.parseDouble("-1.0"))){
            this.lambdaUpdate().eq(BRagDatasetFile::getFileOutId, fileOutId).eq(BRagDatasetFile::getPullVersion, pullVersion)
                    .set(BRagDatasetFile::getProgress, new BigDecimal(progress))
                    .set(BRagDatasetFile::getPullProgressStatus, RagPullFileProgressStatusEnum.PULL_COMPLETE).update();
           return true;
        } else {
            this.lambdaUpdate().eq(BRagDatasetFile::getFileOutId, fileOutId).eq(BRagDatasetFile::getPullVersion, pullVersion)
                    .set(BRagDatasetFile::getProgress, new BigDecimal(progress)).update();
        }
        return false;
    }

    public void makeDatasetProgress(List<BRagDatasetPageVo> ragDatasetPageVoList){
        if(CollectionUtil.isEmpty(ragDatasetPageVoList)){
            return;
        }
        List<Long> collectDatasetIdList = ragDatasetPageVoList.stream().map(BRagDatasetPageVo::getId).collect(Collectors.toList());
        List<BRagDatasetFile> ragDatasetFileList = this.lambdaQuery().in(BRagDatasetFile::getDatasetId, collectDatasetIdList).list();
        if(CollectionUtil.isEmpty(ragDatasetFileList)){
            return;
        }
        Map<Long, List<BRagDatasetFile>> fileGroupMap = ragDatasetFileList.stream().collect(Collectors.groupingBy(BRagDatasetFile::getDatasetId));
        // 2. 处理每个知识库
        for (BRagDatasetPageVo dataset : ragDatasetPageVoList) {
            List<BRagDatasetFile> files = fileGroupMap.getOrDefault(dataset.getId(), Collections.emptyList());
            BigDecimal progress = calcProgressMain(files);
            // 设置到VO或DTO
            dataset.setProgress(progress);
        }
    }


    public BigDecimal calcProgressMain(List<BRagDatasetFile> files) {
        BigDecimal progress = BigDecimal.ZERO;

        if (files.isEmpty()) {
            progress = BigDecimal.ZERO;
        } else {
            files.stream().forEach(f -> {
                if(Objects.isNull(f.getProgress())){
                    f.setProgress(BigDecimal.ZERO);
                }
            });

            boolean allDone = files.stream().allMatch(f ->
                    BigDecimal.ONE.compareTo(f.getProgress()) == 0 // progress==1
            );
            boolean allFailed = files.stream().filter(f -> Objects.nonNull(f.getProgress())).allMatch(f ->
                    BigDecimal.valueOf(-1).compareTo(f.getProgress()) == 0 // progress==-1
                            || f.getPullProgressStatus() == RagPullFileProgressStatusEnum.STOP_PARSE // 停止解析
                            || f.getPullProgressStatus() == RagPullFileProgressStatusEnum.PULL_FAILED // 拉取失败
            );
            if (allDone) {
                progress = BigDecimal.ONE;
            } else if(allFailed) {
                progress = BigDecimal.ZERO;
            } else {
                // 只统计progress>=0的文件
                List<BigDecimal> validProgress = files.stream()
                        .map(bRagDatasetFile -> {
                            if(bRagDatasetFile.getPullProgressStatus() == RagPullFileProgressStatusEnum.STOP_PARSE
                                 || bRagDatasetFile.getPullProgressStatus() == RagPullFileProgressStatusEnum.PULL_FAILED){
                                return BigDecimal.ZERO;
                            }
                            if(Objects.isNull(bRagDatasetFile.getProgress())){
                                return BigDecimal.ZERO;
                            }
                            if(bRagDatasetFile.getProgress().compareTo(BigDecimal.ZERO) < 0){
                                return BigDecimal.ZERO;
                            }
                            return bRagDatasetFile.getProgress();
                        })
                        .collect(Collectors.toList());
                if (!validProgress.isEmpty()) {
                    BigDecimal sum = validProgress.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                    progress = sum.divide(BigDecimal.valueOf(validProgress.size()), 4, BigDecimal.ROUND_HALF_UP);
                } else {
                    progress = BigDecimal.ZERO;
                }
            }
        }
        return progress;
    }


    public List<BRagDatasetFile> getNeedUpdateProgressFileList() {
        return ragDatasetFileMapper.getNeedUpdateProgressFileList();
    }

    @Override
    public CommonResponse<Long> getFileIdByFileOutId(String fileOutId) {
        BRagDatasetFile ragDatasetFile = this.lambdaQuery().eq(BRagDatasetFile::getFileOutId, fileOutId)
                .select(BRagDatasetFile::getId).one();
        if(ragDatasetFile != null){
            return CommonResponse.success(ragDatasetFile.getId());
        }
        return CommonResponse.error("infile未找到该文件！");
    }
}
