package com.sf.quality.utils;

import cn.hutool.core.date.TimeInterval;
import com.obs.services.ObsClient;
import com.obs.services.ObsConfiguration;
import com.obs.services.exception.ObsException;
import com.obs.services.model.AccessControlList;
import com.obs.services.model.CompleteMultipartUploadRequest;
import com.obs.services.model.CompleteMultipartUploadResult;
import com.obs.services.model.DownloadFileRequest;
import com.obs.services.model.DownloadFileResult;
import com.obs.services.model.InitiateMultipartUploadRequest;
import com.obs.services.model.InitiateMultipartUploadResult;
import com.obs.services.model.ListObjectsRequest;
import com.obs.services.model.ObjectListing;
import com.obs.services.model.ObjectMetadata;
import com.obs.services.model.ObsObject;
import com.obs.services.model.PartEtag;
import com.obs.services.model.UploadFileRequest;
import com.obs.services.model.UploadPartResult;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.AESUtil;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 华为OBS工具类
 * @author: JiachengLai
 * @create: 2021-07-27
 **/

@Slf4j
public class HWOBSUtil {
    private static ObsClient obsClient;
    private static final String REALM_NAME = "obs.cn-south-1.myhuaweicloud.com";

    /**
     * 构造ObsClient
     */
    static {
        ObsConfiguration config = new ObsConfiguration();
        config.setSocketTimeout(30000);
        config.setConnectionTimeout(10000);
        config.setEndPoint("https://" + REALM_NAME);
        obsClient = new ObsClient(AESUtil.decrypt("5326A9C1B78EE3F092C86BD5C8718EB97EE40905580A920807E5DC412B31783A")
                , AESUtil.decrypt("C95BF324882EFEC277D5CC2A4A0E711EB4E4D4151E91BE045B41E3D649C63D2C31ABB66B947BE722BD49A1159EF1C2D6"), config);
    }

    /**
     * 判断文件是否存在
     */
    public static Boolean hasObjectMetadata(String bucketName, String bucketFilePath) {
        try {
            ObjectMetadata object = obsClient.getObjectMetadata(bucketName, bucketFilePath);
            return object != null;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 按文件夹分组列举所有对象
     *
     * @param bucketName       桶名称
     * @param bucketFolderPath 桶中文件夹路径
     * @param ignoreFolder     是否忽略文件夹对象
     */
    public static List<ObsObject> listObjects(String bucketName, String bucketFolderPath, Boolean ignoreFolder) {
        List<ObsObject> obsList = new ArrayList<>();
        ListObjectsRequest request = new ListObjectsRequest(bucketName);
        request.setMaxKeys(1000);
        // 设置需要遍历的桶中文件夹
        if (StrUtil.isNotEmpty(bucketFolderPath)) {
            request.setPrefix(bucketFolderPath);
        }
        // 设置文件夹分隔符"/"
        request.setDelimiter("/");
        listObjectsByPrefix(obsList, request, obsClient.listObjects(request));
        /* 判断是否忽略文件夹对象 */
        if (ignoreFolder) {
            obsList = obsList.stream()
                    .filter(e -> {
                        String objectKey = e.getObjectKey();
                        ObjectMetadata metadata = e.getMetadata();
                        return !objectKey.endsWith("/") && metadata.getContentLength() != 0;
                    })
                    .collect(Collectors.toList());
        }

        return obsList;
    }

    /**
     * 遍历递归获取所有的文件信息
     *
     * @param bucketName
     * @param bucketFolderPath
     * @param marker
     * @return
     */
    public static List<ObsObject> listAllObjects(String bucketName, String bucketFolderPath, String marker) {
        List<ObsObject> obsList = new ArrayList<>();
        ListObjectsRequest request = new ListObjectsRequest(bucketName);
        request.setMaxKeys(1000);
        request.setMarker(marker);
        request.setPrefix(bucketFolderPath);
        // 设置文件夹分隔符"/"
        request.setDelimiter("/");
        ObjectListing objectListing = obsClient.listObjects(request);
        obsList.addAll(objectListing.getObjects());
        if (StrUtil.isNotEmpty(objectListing.getNextMarker())) {
            obsList.addAll(listAllObjects(bucketName, bucketFolderPath, objectListing.getNextMarker()));
        }
        return obsList;
    }


    /**
     * 递归列出子文件夹中对象
     */
    static void listObjectsByPrefix(List<ObsObject> obsList, ListObjectsRequest request, ObjectListing result) throws ObsException {
        for (String prefix : result.getCommonPrefixes()) {
            request.setPrefix(prefix);
            result = obsClient.listObjects(request);
            obsList.addAll(result.getObjects());
            // 这里目前只需要拿一级的路径,多级开启递归
            listObjectsByPrefix(obsList, request, result);
        }
    }

    /**
     * 获取对象URL
     *
     * @param bucketName     bucket名称
     * @param bucketFilePath 文件上传到bucket中的路径,含文件名
     * @return 对象URL
     */
    public static String getObjectUrl(String bucketName, String bucketFilePath) {
        String objectUrl = String.format("https://%s.%s/%s", bucketName, REALM_NAME, bucketFilePath);
        // try {
        //     Matcher matcher = RegexUtil.getMatcher("[\\u4e00-\\u9fa5]", objectUrl);
        //     while (matcher.find()) {
        //         String tmp = matcher.group();
        //         objectUrl = objectUrl.replaceAll(tmp, java.net.URLEncoder.encode(tmp, "UTF-8"));
        //     }
        // } catch (UnsupportedEncodingException e) {
        //     log.info("获取OBS中对象URL时Encode失败，桶:{},桶路径:{},ObjectURL:{}", bucketName, bucketFilePath, objectUrl);
        //     e.printStackTrace();
        // }
        log.info("获取OBS中对象URL，桶:{},桶路径:{},ObjectURL:{}", bucketName, bucketFilePath, objectUrl);
        return objectUrl;
    }

    /**
     * 分段上传文件
     *
     * @param bucketName     bucket名称
     * @param bucketFilePath 文件上传到bucket中的路径,含文件名
     * @param filePath       需上传的文件路径,含文件名
     * @return 上传结果
     */
    public static OBSResult breakpointResumeUpload(String bucketName, String bucketFilePath, String filePath) {
        UploadFileRequest request = new UploadFileRequest(bucketName, bucketFilePath);
        // 设置待上传的本地文件，localfile为待上传的本地文件路径，需要指定到具体的文件名
        request.setUploadFile(filePath);
        // 设置分段上传时的最大并发数
        request.setTaskNum(5);
        // 设置分段大小为10MB
        request.setPartSize(10 * 1024 * 1024);
        // 开启断点续传模式
        request.setEnableCheckpoint(true);
        // 文件默认权限公共读
        request.setAcl(AccessControlList.REST_CANNED_PUBLIC_READ);
        try {
            // 进行断点续传上传
            CompleteMultipartUploadResult result = obsClient.uploadFile(request);
            return OBSResult.success(bucketName, bucketFilePath, result.getObjectUrl());
        } catch (ObsException e) {
            // 发生异常时可再次调用断点续传上传接口进行重新上传(这里直接返回失败结果 不做重试)
            return OBSResult.error(bucketName, bucketFilePath, e);
        }
    }

    /**
     * @param bucketName     bucket名称
     * @param bucketFilePath 文件上传到bucket中的路径,含文件名
     * @param filePath       需上传的文件路径,含文件名
     * @return 上传结果
     * 分段上传文件（根据文件路径）
     */
    public static OBSResult multipartUpload(String bucketName, String bucketFilePath, String filePath) {
        return HWOBSUtil.multipartUpload(bucketName, bucketFilePath, new File(filePath));
    }

    /**
     * @param bucketName     bucket名称
     * @param bucketFilePath 文件上传到bucket中的路径,含文件名
     * @param file           需上传的文件
     * @return 上传结果
     * 分段上传文件
     */
    public static OBSResult multipartUpload(String bucketName, String bucketFilePath, File file) {
        String fileName = file.getName();
        log.info("OBS服务：文件开始分段上传...(桶名称{}，路径：{}，上传文件名：{})", bucketName, bucketFilePath, fileName);
        try {
            /* 初始化分段上传任务 */
            InitiateMultipartUploadRequest request = new InitiateMultipartUploadRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(bucketFilePath);
            request.setAcl(AccessControlList.REST_CANNED_PUBLIC_READ);
            InitiateMultipartUploadResult result = obsClient.initiateMultipartUpload(request);

            /* 开始上传段 */
            UploadPartResult uploadPartResult = obsClient.uploadPart(bucketName, bucketFilePath, result.getUploadId(), 1, new FileInputStream(file));

            /* 合并段 */
            CompleteMultipartUploadRequest completeMultipartUploadRequest = new CompleteMultipartUploadRequest();
            completeMultipartUploadRequest.setBucketName(bucketName);
            completeMultipartUploadRequest.setObjectKey(bucketFilePath);
            completeMultipartUploadRequest.setUploadId(result.getUploadId());
            PartEtag partEtag = new PartEtag();
            partEtag.setPartNumber(uploadPartResult.getPartNumber());
            partEtag.setEtag(uploadPartResult.getEtag());
            completeMultipartUploadRequest.getPartEtag().add(partEtag);
            obsClient.completeMultipartUpload(completeMultipartUploadRequest);

            String objectUrl = HWOBSUtil.getObjectUrl(bucketName, bucketFilePath);
            log.info("OBS服务：文件分段上传成功！（桶名称{}，路径：{}，上传文件名：{}）", bucketName, bucketFilePath, fileName);
            return OBSResult.success(bucketName, bucketFilePath, objectUrl);
        } catch (ObsException e) {
            return OBSResult.error(bucketName, bucketFilePath, e);
        } catch (FileNotFoundException e) {
            return OBSResult.error(bucketName, bucketFilePath, "找不到进行分段上传的文件" + file.getAbsolutePath());
        }
    }


    public static OBSResult multipartUploadByFileName(String bucketName, String bucketFilePath, File file) {
        if (bucketFilePath.substring(0, 1).equals("/")) {
            bucketFilePath = bucketFilePath.substring(1);
        }
        if (bucketFilePath.substring(bucketFilePath.length() - 1, bucketFilePath.length()).equals("/")) {
            bucketFilePath = bucketFilePath.substring(0, bucketFilePath.length() - 1);
        }
        String fileName = file.getName();
        bucketFilePath = bucketFilePath + "/" + fileName;
        log.info("OBS服务：文件开始分段上传...(桶名称{}，路径：{}，上传文件名：{})", bucketName, bucketFilePath, fileName);
        try {
            /* 初始化分段上传任务 */
            InitiateMultipartUploadRequest request = new InitiateMultipartUploadRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(bucketFilePath);
            request.setAcl(AccessControlList.REST_CANNED_PUBLIC_READ);
            InitiateMultipartUploadResult result = obsClient.initiateMultipartUpload(request);

            /* 开始上传段 */
            UploadPartResult uploadPartResult = obsClient.uploadPart(bucketName, bucketFilePath, result.getUploadId(), 1, new FileInputStream(file));

            /* 合并段 */
            CompleteMultipartUploadRequest completeMultipartUploadRequest = new CompleteMultipartUploadRequest();
            completeMultipartUploadRequest.setBucketName(bucketName);
            completeMultipartUploadRequest.setObjectKey(bucketFilePath);
            completeMultipartUploadRequest.setUploadId(result.getUploadId());
            PartEtag partEtag = new PartEtag();
            partEtag.setPartNumber(uploadPartResult.getPartNumber());
            partEtag.setEtag(uploadPartResult.getEtag());
            completeMultipartUploadRequest.getPartEtag().add(partEtag);
            obsClient.completeMultipartUpload(completeMultipartUploadRequest);

            String objectUrl = HWOBSUtil.getObjectUrl(bucketName, bucketFilePath);
            log.info("OBS服务：文件分段上传成功！（桶名称{}，路径：{}，上传文件名：{}）", bucketName, bucketFilePath, fileName);
            return OBSResult.success(bucketName, bucketFilePath, objectUrl);
        } catch (ObsException e) {
            return OBSResult.error(bucketName, bucketFilePath, e);
        } catch (FileNotFoundException e) {
            return OBSResult.error(bucketName, bucketFilePath, "找不到进行分段上传的文件" + file.getAbsolutePath());
        }
    }

    /**
     * 断点续传下载（文件）
     */
    public static OBSResult multipartDownload(String bucketName, String bucketFilePath, String downloadFilePath) {
        DownloadFileRequest request = new DownloadFileRequest(bucketName, bucketFilePath);
        // 设置下载对象的本地文件路径
        request.setDownloadFile(downloadFilePath);
        // 设置分段下载时的最大并发数
        request.setTaskNum(5);
        // 设置分段大小为10MB
        request.setPartSize(10 * 1024 * 1024);
        // 开启断点续传模式
        request.setEnableCheckpoint(true);
        try {
            // 进行断点续传下载
            DownloadFileResult result = obsClient.downloadFile(request);
        } catch (ObsException e) {
            // 发生异常时可再次调用断点续传下载接口进行重新下载
            log.error("OBS中文件" + bucketFilePath + "下载失败！！", bucketFilePath);
        }
        return OBSResult.success(bucketName, bucketFilePath);
    }

    /**
     * 断点续传下载（文件夹）
     */
    public static OBSResult multipartDownloadFolder(String bucketName, String bucketPath, String downloadPath) {
        List<ObsObject> obsObjects = HWOBSUtil.listObjects(bucketName, bucketPath, true);
        TimeInterval timer = DateUtil.timer();
        CountDownLatch countDownLatch = new CountDownLatch(obsObjects.size());
        obsObjects.forEach(obsObject -> {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                String objectKey = downloadPath + obsObject.getObjectKey();
                try {
                    HWOBSUtil.multipartDownload(bucketName, obsObject.getObjectKey(), objectKey);
                } catch (Exception e) {
                    log.error(String.format("文件[%s]下载失败，原因：", objectKey), e);
                } finally {
                    countDownLatch.countDown();
                }
            });
        });
        try {
            countDownLatch.await();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        log.info("OBS[{}/{}]下载到[{}]成功！耗时[{}]ms", bucketName, bucketPath, downloadPath, timer.intervalMs());
        return OBSResult.success(bucketName, bucketPath);
    }

    /**
     * 判断存储桶是否存在
     */
    public static Boolean hasBucket(String bucketName) {
        return obsClient.headBucket(bucketName);
    }

    /**
     * 根据前缀列举所有对象
     *
     * @param bucketName 桶名称
     * @param prefix     匹配前缀（eg：“MD1/CAN数据/telemetry_frame/test_123_20220412012345”）
     * @param size       分页大小
     * @return 符合前缀的对象路径 (eg:["MD1/CAN数据/telemetry_frame/test_123_20220412012345_01.dat"])
     */
    public static List<String> listByPrefix(String bucketName, String prefix, Integer size) {
        if (!hasBucket(bucketName)) {
            throw new RuntimeException(String.format("桶%s不存在!", bucketName));
        }

        ListObjectsRequest request = new ListObjectsRequest(bucketName);
        request.setMaxKeys(size);
        request.setPrefix(prefix);
        ObjectListing result = obsClient.listObjects(request);
        return result.getObjects()
                .stream()
                .map(ObsObject::getObjectKey)
                .collect(Collectors.toList());
    }

    /**
     * 关闭OBS客户端
     */
    public static void closeObsClient() {
        if (obsClient != null) {
            try {
                obsClient.close();
                obsClient = null;
            } catch (IOException e) {
            }
        }
    }

    public static void main(String[] args) {
        HWOBSUtil.multipartDownload("qxsjcloud",
                "plan_frame_dat/planFrameData_驭星_七台河站-7.5_海南一号02星_2022-11-11 10:15:18.dat"
                , "E:\\1.dat");
    }

    @Data
    public static class OBSResult {
        /**
         * 操作文件的桶名称
         */
        private String bucketName;

        /**
         * 操作文件在OBS桶中的路径
         */
        private String objectKey;

        /**
         * 上传文件时，文件的名称
         */
        private String fileName;

        /**
         * 上传文件成功后，文件的ObsUrl
         */
        private String objectUrl;

        /**
         * 是否操作成功
         */
        private Boolean status;

        /**
         * 错误消息(缺少必填参数等...)
         */
        private String msg;

        /**
         * ObsException
         */
        private ObsException obsException;

        /**
         * 从OBS服务端返回的响应码
         */
        private Integer responseCode = null;

        /**
         * 从OBS服务端返回的错误码
         */
        private String errorCode = null;

        /**
         * 从OBS服务端返回的详细错误信息
         */
        private String errorMessage = null;

        /**
         * 从OBS服务端返回的请求ID
         */
        private String errorRequestId = null;

        /**
         * 服务端ID
         */
        private String errorHostId = null;

        public OBSResult(String bucketName, String objectKey) {
            this.bucketName = bucketName;
            this.objectKey = objectKey;
        }

        /**
         * OBS操作成功
         *
         * @param bucketName 桶名称
         * @param objectKey  文件上传到bucket中的路径,含文件名
         */
        public static OBSResult success(String bucketName, String objectKey) {
            OBSResult obsResult = new OBSResult(bucketName, objectKey);
            obsResult.setStatus(true);
            log.info("OBS操作成功，桶:{}，桶路径:{}", bucketName, objectKey);
            return obsResult;
        }

        /**
         * OBS操作成功
         *
         * @param bucketName 桶名称
         * @param objectKey  文件上传到bucket中的路径,含文件名
         * @param objectUrl  上传文件成功后，文件的ObsUrl
         */
        public static OBSResult success(String bucketName, String objectKey, String objectUrl) {
            OBSResult obsResult = new OBSResult(bucketName, objectKey);
            obsResult.setStatus(true);
            obsResult.setObjectUrl(objectUrl);
            log.info("OBS操作成功，桶:{}，桶路径:{},ObjectURL:{}", bucketName, objectKey, objectUrl);
            return obsResult;
        }

        /**
         * OBS操作错误
         *
         * @param bucketName   桶名称
         * @param objectKey    文件上传到bucket中的路径,含文件名
         * @param obsException OBS异常
         */
        public static OBSResult error(String bucketName, String objectKey, ObsException obsException) {
            OBSResult obsResult = new OBSResult(bucketName, objectKey);
            obsResult.setStatus(false);
            obsResult.setMsg("OBS错误！");
            obsResult.setObsException(obsException);
            int httpCode = obsException.getResponseCode();
            String errorCode = obsException.getErrorCode();
            String errorMessage = obsException.getErrorMessage();
            String errorRequestId = obsException.getErrorRequestId();
            String errorHostId = obsException.getErrorHostId();
            obsResult.setResponseCode(httpCode);
            obsResult.setErrorCode(errorCode);
            obsResult.setErrorMessage(errorMessage);
            obsResult.setErrorRequestId(errorRequestId);
            obsResult.setErrorHostId(errorHostId);
            log.error("OBS操作失败，桶:{}，桶路径:{}\nHTTPCode:{}\nErrorCode:{},\nErrorMessage:{},\nRequestId:{},\nHostId:{}",
                    bucketName, objectKey, httpCode, errorCode, errorMessage, errorRequestId, errorHostId);
            return obsResult;
        }

        /**
         * 其他非OBS自身错误
         *
         * @param bucketName 桶名称
         * @param objectKey  文件上传到bucket中的路径,含文件名
         * @param errorMsg   错误信息
         */
        public static OBSResult error(String bucketName, String objectKey, String errorMsg) {
            OBSResult obsResult = new OBSResult(bucketName, objectKey);
            obsResult.setStatus(false);
            obsResult.setMsg(errorMsg);
            log.error("OBS工具类方法错误，桶:{}，桶路径:{},错误消息:{}",
                    bucketName, objectKey, errorMsg);
            return obsResult;
        }
    }
}
