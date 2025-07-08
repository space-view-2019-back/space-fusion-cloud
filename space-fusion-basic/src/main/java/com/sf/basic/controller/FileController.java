package com.sf.basic.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ZipUtil;
import com.sf.basic.service.IDSysDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.basic.constant.EnumGlobalConstant;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.PushFileCfg;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 华为云文件接口
 */
@SatPermission(apiDesc = "文件接口", satellite = false)
@Slf4j
@RestController
@RequestMapping("/file")
public class FileController {

    @Autowired
    private IDSysDictService sysDictService;


    private final List<String> accessSuffix = StrUtil.split("jpg|jpeg|png|gif|bmp|pdf|txt|doc|docx|xls|xlsx|ppt|pptx","|");
    private final List<String> PUSH_ACCESS_SUFFIX = StrUtil.split("jar|zip","|");
    /**
     * 文件远程上传
     *
     * @param systemId
     * @param file
     * @return
     */
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传", satellite = false)
    public CommonResponse<String> addFile(
            @RequestParam Long systemId,
            @RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if(!accessSuffix.contains(prefix)){
            return  CommonResponse.error("不支持的文件拓展");
        }
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(sysDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        File tempFile = new File(remoteFileCfg.getStoragePath() + IdUtil.getSnowflake().nextIdStr() + "_" + file.getOriginalFilename());
        /* 文件写入  */
        if (ObjectUtil.isNotNull(file)) {
            try {
                file.transferTo(tempFile);
                log.info("接收成功 {} ===>> {}", file.getOriginalFilename(), tempFile.getPath());
            } catch (IOException e) {
                log.error("报告上传失败！", e);
            }
        }
        return CommonResponse.success(remoteFileCfg.getHostPath() + tempFile.getName());
    }

    @PostMapping("/addPushFile")
    @SatPermission(apiDesc = "发布文件上传", satellite = false)
    public CommonResponse<String> addPushFile(
            @RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if(!PUSH_ACCESS_SUFFIX.contains(prefix)){
            return  CommonResponse.error("不支持的发布文件文件拓展："+prefix);
        }
        PushFileCfg remoteFileCfg = JacksonUtil.parseObject(sysDictService.getValue(SfCoreDictGlobalConstant.PUSH_FILE_CFG), PushFileCfg.class);
        String storagePath = remoteFileCfg.getStoragePathMap().get(prefix);
        File tempFile = new File(storagePath + file.getOriginalFilename());
        /* 文件写入  */
        if (ObjectUtil.isNotNull(file)) {
            try {
                file.transferTo(tempFile);
                log.info("接收成功 {} ===>> {}", file.getOriginalFilename(), tempFile.getPath());
                switch (prefix) {
                    case "zip" -> {
                        String oldZipDirPath = tempFile.getPath().replaceAll("\\.zip", "");
                        FileUtil.del(oldZipDirPath);
                        ZipUtil.unzip(tempFile.getPath(), oldZipDirPath);
                        FileUtil.del(tempFile);
                    }
                    case "jar" -> {
                        //这里有个大BUG，会自己干掉自己，如果有问题，进linux 人工启动..
                        //先保留到目录(/etc/jar/temp/222.jar)
                        // /etc/jar/222.jar
                        String runJarPath =  tempFile.getParentFile().getPath()+File.separator+file.getOriginalFilename();
                        // /etc/jar/back/222.jar
                        String backJarDir =tempFile.getParentFile().getPath()+File.separator+"back"+File.separator;
                        FileUtil.mkdir(backJarDir);
                        String backJarPath =  backJarDir+IdUtil.getSnowflakeNextId()+file.getOriginalFilename();
                        FileUtil.move(new File(runJarPath),new File(backJarPath),Boolean.TRUE);

                        //再将文件移动到组织运行的目录
                        FileUtil.move(tempFile,new File(runJarPath),Boolean.TRUE);

                        // 将要执行的命令和参数分解成一个列表
                        // 这是最安全、最推荐的做法
                        String serviceName = tempFile.getPath().replaceAll("\\.jar", "");
                        ProcessBuilder processBuilder = new ProcessBuilder( "./server.sh",  "r", serviceName);
                        log.info("执行命令{}",processBuilder.command());
                        // 启动进程
                        processBuilder.start();
                    }
                }
            } catch (IOException e) {
                log.error("发布文件文件上传失败！", e);
                return CommonResponse.error("发布文件文件上传失败");
            }
        }
        return CommonResponse.success();
    }

}
