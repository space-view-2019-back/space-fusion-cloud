package com.sf.basic.controller;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.basic.model.bo.file.RemoteFileCfg;
import com.sf.basic.service.IDSysDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.basic.constant.EnumGlobalConstant;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.FileUtil;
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
    
}
