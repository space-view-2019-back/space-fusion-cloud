package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.enums.RagFileAccessModeEnum;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.vo.rag.BRagDatasetFilePageVo;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyService;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.RagFileNameUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * 知识库数据集文件管理控制器
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库数据集文件管理控制器")
@RequestMapping("/ragDatasetFile")
public class RagDatasetFileController {

    @Autowired
    private IBRagDatasetService ragDatasetService;

    @Autowired
    private IBRagDatasetFileService ragDatasetFileService;

    @Autowired
    private DocumentManagementClient documentManagementClient;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IBRagDatasetFileAccessApplyService ragDatasetFileAccessApplyService;

    /**
     * 上传多个文件到知识库数据集（传统方式，使用临时文件）
     *
     * @param datasetOutId 数据集外部ID
     * @param files        上传的多个文件
     * @param folderId     文件夹ID 长传到根目录是0
     * @return 上传结果
     * 可用
     */
    @SatPermission(apiDesc = "上传多个文件到知识库数据集（传统方式，使用临时文件）")
    @PostMapping("/uploads/legacy")
    public CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadMultipleFilesLegacy(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(value = "folderId", required = false) Long folderId) {
        return ragDatasetFileService.uploadMultipleFilesLegacy(datasetOutId, files, folderId, getCurrentUserId());
    }

    /**
     * 解析文档
     *
     * @param datasetOutId 数据集外部ID
     * @param fileOutId    文件外部ID
     * @return 解析结果
     */
    @SatPermission(apiDesc = "解析文档")
    @PostMapping("/parse")
    public CommonResponse<?> parseDocument(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.parseDocument(datasetOutId, fileOutId, getCurrentUserId());
    }

    /**
     * 停止解析文档
     *
     * @param datasetOutId 数据集外部ID
     * @param fileOutId    文件外部ID
     * @return 停止解析结果
     */
    @SatPermission(apiDesc = "停止解析文档")
    @PostMapping("/stopParse")
    public CommonResponse<?> stopParseDocument(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.stopParseDocument(datasetOutId, fileOutId, getCurrentUserId());
    }

    /**
     * 删除文档
     *
     * @param datasetOutId 数据集外部ID
     * @param fileOutId    文件外部ID
     * @return 删除结果
     */
    @SatPermission(apiDesc = "删除文档")
    @PostMapping("/delete")
    public CommonResponse<?> deleteDocument(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.deleteDocument(datasetOutId, fileOutId, getCurrentUserId());
    }

    /**
     * 获取当前登录用户ID
     *
     * @return 用户ID
     */
    private Long getCurrentUserId() {
        return Long.valueOf(SpaceFusionStpUtil.getLoginId().toString());
    }

    /**
     * 获取文件扩展名（不含点号）
     *
     * @param fileName 文件名
     * @return 扩展名（小写），无扩展名返回空字符串
     */
    private String getFileExtension(String fileName) {
        if (StrUtil.isBlank(fileName)) {
            return "";
        }
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDotIndex + 1).toLowerCase();
    }

    /**
     * 判断文件类型是否支持查看
     * 仅支持 docx、xlsx、pptx
     *
     * @param fileExtension 文件扩展名（小写）
     * @return 是否支持查看
     */
    private boolean isViewableFileType(String fileExtension) {
        if (StrUtil.isBlank(fileExtension)) {
            return false;
        }
        return "docx".equals(fileExtension)
                || "xlsx".equals(fileExtension)
                || "pptx".equals(fileExtension)
                || "pdf".equals(fileExtension);
    }

    /**
     * 获取文档列表
     *
     * @param datasetOutId 数据集外部ID
     * @param keywords     关键词搜索
     * @param page         页码
     * @param pageSize     每页大小
     * @return 文档列表
     */
    @SatPermission(apiDesc = "获取文档列表")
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
     *
     * @param datasetOutId 数据集外部ID
     * @param queryParams  查询参数
     * @return 文档列表
     */
    @SatPermission(apiDesc = "获取文档列表（高级查询）")
    @PostMapping("/listAdvanced")
    public CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsAdvanced(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody(required = false) Map<String, Object> queryParams) {
        return ragDatasetFileService.listDocuments(datasetOutId, queryParams);
    }


    /**
     * 获取文档列表（本地）
     *
     * @param datasetOutId 数据集外部ID
     * @param keywords     关键词搜索
     * @param page         页码
     * @param pageSize     每页大小
     * @return 文档列表
     */
    @SatPermission(apiDesc = "获取文档列表（本地）")
    @PostMapping("/localList")
    public CommonResponse<Page<BRagDatasetFilePageVo>> localListDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam(value = "keywords", required = false) String keywords,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize) {
        try {
            // 调用service层方法查询本地数据库
            Page<BRagDatasetFilePageVo> resultPage =
                    ragDatasetFileService.localListDocuments(datasetOutId, keywords, page, pageSize);

            return CommonResponse.success(resultPage);
        } catch (Exception e) {
            log.error("获取本地文档列表失败: {}", e.getMessage(), e);
            return CommonResponse.error("获取本地文档列表失败: " + e.getMessage());
        }
    }

    /**
     * 批量解析文档
     *
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds   文件外部ID列表
     * @return 解析结果
     */
    @SatPermission(apiDesc = "批量解析文档")
    @PostMapping("/batchParse")
    public CommonResponse<?> parseDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.parseDocuments(datasetOutId, fileOutIds, getCurrentUserId());
    }

    /**
     * 批量停止解析文档
     *
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds   文件外部ID列表
     * @return 停止解析结果
     */
    @SatPermission(apiDesc = "批量停止解析文档")
    @PostMapping("/batchStopParse")
    public CommonResponse<?> stopParseDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.stopParseDocuments(datasetOutId, fileOutIds, getCurrentUserId());
    }

    /**
     * 批量删除文档
     *
     * @param datasetOutId 数据集外部ID
     * @param fileOutIds   文件外部ID列表
     * @return 删除结果
     */
    @SatPermission(apiDesc = "批量删除文档")
    @PostMapping("/batchDelete")
    public CommonResponse<?> deleteDocuments(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestBody List<String> fileOutIds) {
        return ragDatasetFileService.deleteDocuments(datasetOutId, fileOutIds, getCurrentUserId());
    }

    /**
     * 下载文档
     *
     * @param datasetOutId 数据集外部ID
     * @param fileOutId    文件外部ID
     * @return 文件字节数组
     */
    /*@SatPermission(apiDesc = "下载文档", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping(value = "/download", produces = "application/octet-stream")
    public ResponseEntity<byte[]> downloadDocument(
            @RequestParam(value = "datasetOutId", required = false) String datasetOutId,
            @RequestParam("fileOutId") String fileOutId,
            @RequestParam(value = "fileName", required = false) String fileName) {
        try {
            if (StrUtil.isBlank(datasetOutId)) {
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
    }*/


    /**
     * 访问文件（支持查看和下载两种模式）
     * <p>
     * 通过 Header X-Access-Mode 区分：
     * - view: 查看模式（inline），无需审批权限校验
     * - download: 下载模式（attachment），需要审批权限校验和次数扣减
     * </p>
     *
     * @param datasetOutId 数据集外部ID
     * @param fileId    文件ID
     * @return 文件字节数组
     */
    @SatPermission(apiDesc = "访问文件（支持查看和下载两种模式）")
    @PostMapping(value = "/accessFile", produces = "application/octet-stream")
    public ResponseEntity<byte[]> accessFile(
            @RequestParam(value = "datasetOutId", required = false) String datasetOutId,
            @RequestParam("fileId") Long fileId,
            @RequestParam(value = "accessApplyId", required = false) Long accessApplyId,
            HttpServletRequest request
    ) {
        String reqInfo = CommonUtil.getClientIP(request);
        log.info("{} 当前请求IP {}", SpaceFusionStpUtil.getLoginInfo().getUsername(), reqInfo);
        List<String> ipConfigs = JacksonUtil.jsonToList(customDictService.getValue("RAG_DATA_ACCESS_IP_LIST"), String.class);
        AtomicBoolean accessAtom = new AtomicBoolean(false);
        for (String ipConfig : ipConfigs) {
            if (reqInfo.indexOf(ipConfig) == 0) {
                accessAtom.set(true);
                break;
            }
        }
        if (!accessAtom.get()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        // 从 Header 获取访问模式：view（查看）或 download（下载）
        String accessMode = request.getHeader("down-access-mode");
        if (StrUtil.isBlank(accessMode)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("缺少模式参数".getBytes());
        }

        RagFileAccessModeEnum accessModeEnum = RagFileAccessModeEnum.getByMode(accessMode);
        if (accessModeEnum == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("模式参数无效".getBytes());
        }

        boolean isDownloadMode = RagFileAccessModeEnum.DOWN.equals(accessModeEnum);

        // 查询本地数据库获取文件的原始名称和内部ID
        BRagDatasetFile fileRecord = ragDatasetFileService.lambdaQuery()
                .eq(BRagDatasetFile::getId, fileId)
                .one();

        if (fileRecord == null) {
            log.warn("未找到文件记录，fileId: {}", fileId);
            return ResponseEntity.notFound().build();
        }

//        Long fileId = fileRecord.getId(); // 内部文件ID
        String fileOutId = fileRecord.getFileOutId();
        Long currentUserId = getCurrentUserId();

        if(RagFileAccessModeEnum.DOWN.equals(accessModeEnum) && Objects.isNull(accessApplyId)){
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("未传入审批参数".getBytes());
        }

        // 查看模式下只能查看 docx, xlsx, pptx，pdf 文件
        if (RagFileAccessModeEnum.VIEW.equals(accessModeEnum)) {
            String fileName = fileRecord.getFileName();
            if (StrUtil.isBlank(fileName)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("无法获取文件名，不支持查看".getBytes());
            }
            String fileExtension = getFileExtension(fileName);
            if (!isViewableFileType(fileExtension)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("查看模式仅支持 docx、xlsx、pptx、pdf 格式的文件".getBytes());
            }
        }

        // 下载模式需要校验审批权限
        if (isDownloadMode) {
            boolean hasAccess = ragDatasetFileAccessApplyService.checkAndDecrementDownloadCount(currentUserId, fileId, accessApplyId);
            if (!hasAccess) {
                log.warn("用户{}无权限下载文件{}，或下载次数不足", currentUserId, fileId);
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("无下载权限或下载次数不足，请申请审批".getBytes());
            }
        }

        try {
            if (StrUtil.isBlank(datasetOutId)) {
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
            fileName = RagFileNameUtil.removeFirstBracketPair(fileName);
            // 对文件名进行URL编码
            String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");

            HttpHeaders headers = new HttpHeaders();
            // 根据访问模式设置 Content-Disposition
            String disposition = isDownloadMode ? "attachment" : "inline";
            headers.add("Content-Disposition", disposition + "; filename*=UTF-8''" + encodedFileName);
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentLength(fileData.length);

            return new ResponseEntity<>(fileData, headers, HttpStatus.OK);
        } catch (Exception e) {
            log.error("文件访问失败: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 根据文件外部文件ID获取数据集外部ID
     */
    @SatPermission(apiDesc = "根据文件外部文件ID获取数据集外部ID")
    @PostMapping("/getDatasetOutIdByFileOutId")
    public CommonResponse<String> getDatasetOutIdByFileOutId(@RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.getDatasetOutIdByFileOutId(fileOutId);
    }

    /**
     * 根据外部文件id获取内部文件id
     */
    @SatPermission(apiDesc = "根据外部文件id获取内部文件id")
    @PostMapping("/getFileIdByFileOutId")
    public CommonResponse<Long> getFileIdByFileOutId(@RequestParam("fileOutId") String fileOutId) {
        return ragDatasetFileService.getFileIdByFileOutId(fileOutId);
    }

    /**
     * 更新文档名称
     *
     * @param datasetOutId 知识库外部ID
     * @param fileOutId    文件外部ID
     * @param name         新的文件名称
     * @return 更新结果
     */
    @SatPermission(apiDesc = "更新文档名称")
    @PostMapping("/updateDocumentName")
    public CommonResponse<?> updateDocumentName(
            @RequestParam("datasetOutId") String datasetOutId,
            @RequestParam("fileOutId") String fileOutId,
            @RequestParam("name") String name) {
        try {
            return ragDatasetFileService.updateDocumentName(datasetOutId, fileOutId, name);
        } catch (Exception e) {
            log.error("更新文档名称失败", e);
            return CommonResponse.error("更新文档名称失败: " + e.getMessage());
        }
    }


    /**
     * 移动文件到文件夹
     *
     * @param fileOutId 外部文件id
     * @param folderId
     * @return
     */
    @SatPermission(apiDesc = "移动文件到文件夹")
    @PostMapping("/moveFileToFolder")
    public CommonResponse<Void> moveFileToFolder(@RequestParam Long fileOutId,
                                                 @RequestParam Long folderId) {
        ragDatasetFileService.moveFileToFolder(fileOutId, folderId);
        return CommonResponse.success();
    }

    /**
     * 获取文件夹中的文件
     *
     * @param folderId
     * @param datasetOutId 内部数据集外部id
     * @return
     */
    @SatPermission(apiDesc = "获取文件夹中的文件")
    @PostMapping("/getFilesInFolder")
    public CommonResponse<List<BRagDatasetFilePageVo>> getFilesInFolder(
            @RequestParam(required = false) Long folderId,
            @RequestParam("datasetOutId") String datasetOutId) {

        QueryWrapper<BRagDatasetFile> query = new QueryWrapper<>();
        query.eq("dataset_out_id", datasetOutId);

        if (folderId != null) {
            query.eq("folder_id", folderId);
        } else {
            // 查询根目录文件(folderId为0)
            query.eq("folder_id", 0L);
        }
        List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.list(query);
        if (CollectionUtil.isNotEmpty(ragDatasetFileList)) {
            List<String> ragDatasetFileOutIdList = ragDatasetFileList.stream().map(BRagDatasetFile::getFileOutId).collect(Collectors.toList());
            Page<BRagDatasetFilePageVo> resultPage =
                    ragDatasetFileService.localListDocuments(datasetOutId, null, 1, 100000000);
            List<BRagDatasetFilePageVo> ragDatasetFilePageVoList = resultPage.getRecords();
            if (CollectionUtil.isNotEmpty(ragDatasetFilePageVoList)) {
                // 筛选数据库查出来的id
                List<BRagDatasetFilePageVo> ragDatasetFilePageVoNewList = ragDatasetFilePageVoList.stream()
                        .filter(bRagDatasetFilePageVo -> ragDatasetFileOutIdList.contains(bRagDatasetFilePageVo.getId()))
                        .collect(Collectors.toList());
                return CommonResponse.success(ragDatasetFilePageVoNewList);
            }
        } else {
            return CommonResponse.success(new ArrayList<>());
        }
        return CommonResponse.success(new ArrayList<>());
    }

}
