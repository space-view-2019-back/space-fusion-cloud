package com.ht.cloud.utils;

import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.HWOBSUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.File;

/**
 * @program: sat-manager-cloud-common-dev
 * @description: 公共存储空间工具类
 * @author: JiachengLai
 * @create: 2023-02-07
 **/

@Slf4j
public class PublicStorageUtil {
    public static final String ROOT_PATH = File.separator + "sat_data" + File.separator;

    public static String getRootPath() {
        return ROOT_PATH;
    }

    public static String concatPath(String path) {
        return getRootPath() + path;
    }

    /**
     * 获取公共存储空间文件
     *
     * @param path 文件路径
     */
    public static File getFile(String path) throws Exception {
        File file = new File(ROOT_PATH + path);
        if (!file.exists()) {
           throw new InvalidParamException(String.format("路径中指定文件[%s%s]不存在！", ROOT_PATH, path));
        }
        log.info(String.format("路径中指定文件[%s%s]获取成功！", ROOT_PATH, path));
        return file;
    }

    /**
     * 获取公共存储空间文件，若文件不存在则从OBS下载
     *
     * @param path       文件路径
     * @param bucketName 存储桶名称
     * @param bucketPath 存储桶中路径
     */
    public static File getFolderByOBS(String path, String bucketName, String bucketPath) throws Exception {
        /* 获取文件夹名称 */
        String[] split = bucketPath.split("/");
        String folderName = split[split.length - 1];

        /* 优先查看本地是否存在文件 */
        try {
            return getFile(folderName);
        } catch (Exception e) {
            log.info(String.format("路径中指定文件夹[%s%s]不存在！", ROOT_PATH, path));
        }
        log.info(String.format("正在从OBS中BucketName：[%s] BucketPath：[%s]下载指定文件！", bucketName, bucketPath));
        HWOBSUtil.multipartDownloadFolder(bucketName, bucketPath, path);
        log.info("OBS文件下载完成！");
        return getFile(folderName);
    }


    public static void main(String[] args) {
        String path = "E:\\testOrekitData\\";
        HWOBSUtil.multipartDownloadFolder("qx-common-assets", "orekit-data", path);
        System.out.println();
    }
}
