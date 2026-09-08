package com.sf.core.utils;

import cn.hutool.core.date.TimeInterval;
import com.aliyun.oss.*;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.aliyun.oss.common.comm.SignVersion;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.OSSObject;
import com.aliyun.oss.model.OSSObjectSummary;
import com.aliyun.oss.model.UploadFileResult;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 华为OBS工具类
 * @author: JiachengLai
 * @create: 2021-07-27
 **/

@Slf4j
public class HWOBSUtil {
    private static final OSS ossClient;

    public static String accessKeyId = AESUtil.decrypt("EA0EC7A0F6BB7B9B3BB90B74570FD704D49F05B6B739047AFD62152373BB1F6A");
    public static String secretAccessKey = AESUtil.decrypt("D1B56C8106D68D6C9874E0B21174A945F3F307A31502B5E41CE1470AD74B5305");
    public static String  REGION = "cn-guangzhou";

    //构造Client
    static {
        DefaultCredentialProvider provider = new DefaultCredentialProvider(accessKeyId , secretAccessKey);
        ClientBuilderConfiguration clientBuilderConfiguration = new ClientBuilderConfiguration();
        // 显式声明使用V4签名算法
        clientBuilderConfiguration.setSignatureVersion(SignVersion.V4);

        // 初始化OSS客户端
        // 填写Bucket所在地域。以华东1（杭州）为例，Region填写为cn-hangzhou。
        // Endpoint以华东1（杭州）为例，其它Region请按实际情况填写。
        String ENDPOINT = "https://oss-cn-guangzhou.aliyuncs.com";
        ossClient = OSSClientBuilder.create()
                .credentialsProvider(provider)
                .clientConfiguration(clientBuilderConfiguration)
                .region(REGION)
                .endpoint(ENDPOINT)
                .build();
    }


    public static void main(String[] args) throws Exception {

            String ret = multipartUpload("space-fusion-tmp","file/test.dat",new File("D:\\111\\222\\test2.dat"),60L);

        System.out.println(ret);
//            multipartUpload("qxsj-plat-ais","test",new File("D:\\111\\222\\1111"));
//            multipartDownload("qxsj-plat-ais","test/test.dat","D:\\111\\222\\test2.dat");
//        multipartDownloadFolder("qxsj-plat-ais","test/1111","D:\\111\\222");



//        String bucketFilePath = "D:\\111\\222\\1111";
//        File file = new File("D:\\111\\222\\1111222.dat");
//
//        if(!FileUtil.getSuffix(bucketFilePath).equals(FileUtil.getSuffix(file.getName()))){
//            bucketFilePath =  bucketFilePath+File.separator+file.getName();
//        }

//        System.out.println(bucketFilePath);
    }


    /**
     * 判断文件是否存在
     */
    public static Boolean hasObjectMetadata(String bucketName, String bucketFilePath) {
        try {
            // 判断文件是否存在。如果返回值为true，则文件存在，否则存储空间或者文件不存在。
            // 设置是否进行重定向或者镜像回源。默认值为true，表示忽略302重定向和镜像回源；如果设置isINoss为false，则进行302重定向或者镜像回源。
            //boolean isINoss = true;
            return  ossClient.doesObjectExist(bucketName, bucketFilePath);
        } catch (OSSException oe) {
            log.info("hasObjectMetadata OSSException :{}", oe.getMessage());
        } catch (ClientException ce) {
            log.info("hasObjectMetadata ClientException :{}", ce.getMessage());
        }
        return false;
    }


    /**
     * @param bucketName     bucket名称
     * @param bucketFilePath 文件上传到bucket中的路径,含文件名
     * @param file           需上传的文件
     * @return 上传结果
     * 分段上传文件
     */
    public static String multipartUpload(String bucketName, String bucketFilePath, File file) {
        if(!FileUtil.getSuffix(bucketFilePath).equals(FileUtil.getSuffix(file.getName()))){
            bucketFilePath =  bucketFilePath+File.separator+file.getName();
        }
        try {
            com.aliyun.oss.model.ObjectMetadata meta = new com.aliyun.oss.model.ObjectMetadata();
            // 通过UploadFileRequest设置多个参数。
            // 依次填写Bucket名称（例如examplebucket）以及Object完整路径（例如exampledir/exampleobject.txt），Object完整路径中不能包含Bucket名称。

            com.aliyun.oss.model.UploadFileRequest uploadFileRequest = new com.aliyun.oss.model.UploadFileRequest(bucketName,bucketFilePath);

            // 通过UploadFileRequest设置单个参数。
            // 填写本地文件的完整路径，例如D:\\localpath\\examplefile.txt。如果未指定本地路径，则默认从示例程序所属项目对应本地路径中上传文件。
            uploadFileRequest.setUploadFile(file.getPath());
            // 指定上传并发线程数，默认值为1。
            uploadFileRequest.setTaskNum(5);
            // 指定上传的分片大小，单位为字节，取值范围为100 KB~5 GB。默认值为100 KB。
            uploadFileRequest.setPartSize(1024 * 1024);
            // 开启断点续传，默认关闭。
            uploadFileRequest.setEnableCheckpoint(true);
            // 记录本地分片上传结果的文件。上传过程中的进度信息会保存在该文件中，如果某一分片上传失败，再次上传时会根据文件中记录的点继续上传。上传完成后，该文件会被删除。
            // 如果未设置该值，默认与待上传的本地文件同路径，名称为${uploadFile}.ucp。
            uploadFileRequest.setCheckpointFile("yourCheckpointFile");
            // 文件的元数据。
            uploadFileRequest.setObjectMetadata(meta);
            // 设置上传回调，参数为Callback类型。
            //uploadFileRequest.setCallback("yourCallbackEvent");
            // 断点续传上传。
            UploadFileResult uploadFileResult =  ossClient.uploadFile(uploadFileRequest);
            return uploadFileResult.getMultipartUploadResult().getLocation();
        } catch (OSSException oe) {
            log.info("multipartUpload OSSException :{}", oe.getMessage());
        } catch (Throwable ce) {
            log.info("multipartUpload ClientException :{}", ce.getMessage());
        }
        return null;

    }

    public static String multipartUploadByFileName(String bucketName, String bucketFilePath, File file) {
        return multipartUpload(bucketName, bucketFilePath, file);
    }

/*    *//**
     * 分段上传文件并生成有效期内的预签名下载 URL
     *
     * @param bucketName     bucket 名称
     * @param bucketFilePath 文件上传到 bucket 中的路径（含文件名）
     * @param file           需上传的本地文件
     * @param expSec         预签名 URL 有效期（秒）
     * @return 预签名下载 URL；若上传失败则返回 null
     *//*
    public static String multipartUpload(String bucketName, String bucketFilePath, File file, Long expSec) {
        String finalPath = bucketFilePath;
        if (!cn.hutool.core.io.FileUtil.getSuffix(bucketFilePath).equals(cn.hutool.core.io.FileUtil.getSuffix(file.getName()))) {
            finalPath = bucketFilePath + "/" + file.getName();
        }
        String location = multipartUpload(bucketName, finalPath, file);
        if (location == null) {
            return null;
        }
        try {
            java.util.Date expiration = new java.util.Date(System.currentTimeMillis() + expSec * 1000L);
            java.net.URL url = ossClient.generatePresignedUrl(bucketName, finalPath, expiration);
            return url != null ? url.toString() : location;
        } catch (Exception e) {
            log.warn("multipartUpload 生成预签名URL失败，返回上传路径: {}", e.getMessage());
            return location;
        }
    }*/

    /**
     * 断点续传下载（文件）
     */
    public static boolean multipartDownload(String bucketName, String bucketPath, String downloadPath) {
        TimeInterval timer = DateUtil.timer();
        try {
            // 下载Object到本地文件，并保存到指定的本地路径中。如果指定的本地文件存在会覆盖，不存在则新建。
            // 如果未指定本地路径，则下载后的文件默认保存到示例程序所属项目对应本地路径中。
            ossClient.getObject(new com.aliyun.oss.model.GetObjectRequest(bucketName, bucketPath), new File(downloadPath));
            log.info("multipartDownload OBS[{}/{}]下载到[{}]成功！耗时[{}]ms", bucketName, bucketPath, downloadPath, timer.intervalMs());
            return true;
        }catch (OSSException oe) {
            log.info("multipartDownload OSSException :{}", oe.getMessage());
        } catch (ClientException ce) {
            log.info("multipartDownload ClientException :{}", ce.getMessage());
        }
        return false;
    }

    /**
     * 流式下载对象内容到输出流（不落盘，适用于通过HTTP响应代理下载大文件）
     *
     * @param bucketName bucket名称
     * @param objectKey  对象在bucket中的完整路径（含文件名）
     * @param out        输出流，一般为HTTP响应输出流
     * @return 是否下载成功
     */
    public static boolean downloadToOutputStream(String bucketName, String objectKey, OutputStream out) {
        TimeInterval timer = DateUtil.timer();
        try (OSSObject ossObject = ossClient.getObject(bucketName, objectKey);
             InputStream in = ossObject.getObjectContent()) {
            byte[] buffer = new byte[1024 * 1024];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
            log.info("downloadToOutputStream OBS[{}/{}]流式下载成功！耗时[{}]ms", bucketName, objectKey, timer.intervalMs());
            return true;
        } catch (OSSException oe) {
            log.info("downloadToOutputStream OSSException :{}", oe.getMessage());
        } catch (ClientException ce) {
            log.info("downloadToOutputStream ClientException :{}", ce.getMessage());
        } catch (IOException e) {
            log.info("downloadToOutputStream IOException :{}", e.getMessage());
        }
        return false;
    }


    /**
     * 断点续传下载（文件夹）
     */
    public static void multipartDownloadFolder(String bucketName, String bucketPath, String localDownloadPath) {
        TimeInterval timer = DateUtil.timer();
        String nextMarker = null,folderPrefix=StrUtil.EMPTY;
        com.aliyun.oss.model.ObjectListing objectListing;
        log.info("开始批量下载文件...");
        log.info("源路径: {}", bucketName);
        log.info("本地路径: {}", localDownloadPath);
        log.info("----------------------------------------");

        String  folder =  FileUtil.getName(bucketPath);

        do {
            // 列举文件
            com.aliyun.oss.model.ListObjectsRequest listObjectsRequest = new com.aliyun.oss.model.ListObjectsRequest(bucketName)
                    .withPrefix(folderPrefix)
                    .withMarker(nextMarker)
                    .withMaxKeys(1000); // 每次最多列举1000个文件

            objectListing = ossClient.listObjects(listObjectsRequest);
            List<OSSObjectSummary> sums = objectListing.getObjectSummaries();

            for (OSSObjectSummary s : sums) {
                // 跳过文件夹（以/结尾的对象）
                if (!s.getKey().startsWith(bucketPath)) {
                    continue;
                }
                try {
                    // 构造本地文件路径
                    String localFilePath = constructLocalFilePath(localDownloadPath, s.getKey(), folderPrefix);



                    // 创建本地文件的父目录
                    File localFile = new File(localFilePath);
                    createDirectoryIfNotExists(localFile.getParent());
                    // 检查文件是否已存在，避免重复下载
                    if(StrUtil.isBlank(FileUtil.getSuffix(localFilePath))){
                        createDirectoryIfNotExists(localFile.getPath());
                        continue;
                    }
                    if (  localFile.exists() && localFile.length() == s.getSize()) {
                        log.info("文件已存在，跳过下载: {}", s.getKey());
                        continue;
                    }
                    // 下载文件
                    log.info("正在下载: {} -> {}", s.getKey(), localFilePath);
                    ossClient.getObject(new GetObjectRequest(bucketName, s.getKey()), localFile);

                } catch (Exception e) {
                    log.error("下载文件失败: {}, 错误: {}", s.getKey(), e.getMessage());
                    // 记录详细错误信息用于调试
                    if (e instanceof OSSException oe) {
                        log.error("OSS错误码: {}, 请求ID: {}", oe.getErrorCode(), oe.getRequestId());
                    }
                }
            }
            nextMarker = objectListing.getNextMarker();
        } while (objectListing.isTruncated());
        log.info("multipartDownloadFolder OBS[{}/{}]下载到[{}]成功！耗时[{}]ms", bucketName, bucketPath, localDownloadPath, timer.intervalMs());
    }

    /**
     * 创建目录（如果不存在）
     * @param dirPath 目录路径
     */
    private static void createDirectoryIfNotExists(String dirPath) {
        if (dirPath == null || dirPath.isEmpty()) {
            return;
        }
        try {
            File dir = new File(dirPath);
            if (!dir.exists()) {
                boolean created = dir.mkdirs();
                if (created) {
                    log.info("创建目录: {}", dirPath);
                } else if (!dir.exists()) {
                    throw new IOException("无法创建目录: " + dirPath);
                }
            }
        } catch (Exception e) {
            log.error("创建目录失败: " + dirPath + ", 错误: " + e.getMessage());
           throw new InvalidParamException("创建目录失败", e);
        }
    }

    /**
     * 构造本地文件路径
     * @param localDownloadPath 本地下载根目录
     * @param objectKey OSS对象键
     * @param folderPrefix 文件夹前缀
     * @return 本地文件完整路径
     */
    private static String constructLocalFilePath(String localDownloadPath, String objectKey, String folderPrefix) {
        // 移除前缀，保持相对路径结构
        String relativePath = objectKey;
        if (folderPrefix != null && !folderPrefix.isEmpty() && objectKey.startsWith(folderPrefix)) {
            relativePath = objectKey.substring(folderPrefix.length());
        }

        // 确保路径分隔符正确
        String normalizedPath = localDownloadPath.endsWith(File.separator) ?
                localDownloadPath : localDownloadPath + File.separator;

        return normalizedPath + relativePath.replace("/", File.separator);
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
        return new ArrayList<>();
    }

    /**
     * 私有桶文件上传
     * @param bucketName        bucket名称
     * @param bucketFilePath    文件上传到bucket中的路径,含文件名
     * @param file              需上传的文件
     * @param expSec            过期时间(秒)
     * @return  文件有效期内的URL地址
     * 分段上传文件
     */
    public static String multipartUpload(String bucketName, String bucketFilePath, File file,Long expSec) {
        if(!FileUtil.getSuffix(bucketFilePath).equals(FileUtil.getSuffix(file.getName()))){
            bucketFilePath =  bucketFilePath+File.separator+file.getName();
        }
        try {
            com.aliyun.oss.model.ObjectMetadata meta = new com.aliyun.oss.model.ObjectMetadata();
            // 通过UploadFileRequest设置多个参数。
            // 依次填写Bucket名称（例如examplebucket）以及Object完整路径（例如exampledir/exampleobject.txt），Object完整路径中不能包含Bucket名称。

            com.aliyun.oss.model.UploadFileRequest uploadFileRequest = new com.aliyun.oss.model.UploadFileRequest(bucketName,bucketFilePath);

            // 通过UploadFileRequest设置单个参数。
            // 填写本地文件的完整路径，例如D:\\localpath\\examplefile.txt。如果未指定本地路径，则默认从示例程序所属项目对应本地路径中上传文件。
            uploadFileRequest.setUploadFile(file.getPath());
            // 指定上传并发线程数，默认值为1。
            uploadFileRequest.setTaskNum(5);
            // 指定上传的分片大小，单位为字节，取值范围为100 KB~5 GB。默认值为100 KB。
            uploadFileRequest.setPartSize(1024 * 1024);
            // 开启断点续传，默认关闭。
            uploadFileRequest.setEnableCheckpoint(true);
            // 记录本地分片上传结果的文件。上传过程中的进度信息会保存在该文件中，如果某一分片上传失败，再次上传时会根据文件中记录的点继续上传。上传完成后，该文件会被删除。
            // 文件的元数据。
            uploadFileRequest.setObjectMetadata(meta);
            // 设置上传回调，参数为Callback类型。
            //uploadFileRequest.setCallback("yourCallbackEvent");
            // 断点续传上传。
            UploadFileResult uploadFileResult =  ossClient.uploadFile(uploadFileRequest);
            Date expiration = new Date(System.currentTimeMillis() + expSec * 1000L);
            URL url = ossClient.generatePresignedUrl(bucketName, bucketFilePath, expiration);
            return url.toString();
        } catch (Exception oe) {
            log.info("multipartUpload Exception :{}", oe.getMessage());
        }  catch (Throwable ce) {
            log.info("multipartUpload ClientException :{}", ce.getMessage());
        }
        return null;
    }

}
