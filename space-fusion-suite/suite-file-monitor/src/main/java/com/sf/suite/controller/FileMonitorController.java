package com.sf.suite.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.suite.constant.SfSuiteCustomDictLabelConstant;
import com.sf.suite.model.bo.FileHandleCfg;
import com.sf.suite.model.dto.FileHandleEventDTO;
import com.sf.suite.model.entity.BFmComputer;
import com.sf.suite.model.entity.RFmComputerUser;
import com.sf.suite.model.entity.SFmHandleFileLogs;
import com.sf.suite.model.enums.FileHandleStatusEnum;
import com.sf.suite.service.IBFmComputerService;
import com.sf.suite.service.IDCustomDictService;
import com.sf.suite.service.IRFmComputerUserService;
import com.sf.suite.service.ISFmHandleFileLogsService;
import com.sf.suite.util.ServiceUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;


/**
 * 文件监视相关
 */
@Slf4j
@RestController
@RequestMapping("/file-monitor")
@SatPermission(apiDesc = "/计划相关接口")
public class FileMonitorController {

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IRFmComputerUserService fmComputerUserService;


    @Autowired
    private ISFmHandleFileLogsService fmHandleFileLogsService;

    //为了避免文件污染和保留文件完整性，直接使用ZIP
    private final List<String> ACCESS_IMPORT_SUFFIX = StrUtil.split("zip", "|");

    /**
     * 文件远程上传
     *
     * @param file
     * @return
     */
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传")
    public CommonResponse<String> addFile(
            @RequestParam Long dataId,
            @RequestParam MultipartFile file) {
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if (!ACCESS_IMPORT_SUFFIX.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展: " + prefix);
        }

        SFmHandleFileLogs fileLogs = fmHandleFileLogsService.getById(dataId);
        if (ObjectUtil.isNull(fileLogs)) {
            return CommonResponse.error("dataId错误：" + dataId);
        }
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(customDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        File tempFile = new File(remoteFileCfg.getStoragePath() + IdUtil.getSnowflake().nextIdStr() + "_" + file.getOriginalFilename());
        /* 文件写入  */
        if (ObjectUtil.isNotNull(file)) {
            try {
                file.transferTo(tempFile);
                log.info("接收成功 {} ===>> {}", file.getOriginalFilename(), tempFile.getPath());
                fmHandleFileLogsService.lambdaUpdate().eq(SFmHandleFileLogs::getId, fileLogs.getId())
                        .set(SFmHandleFileLogs::getHandleStatus, FileHandleStatusEnum.UPLOAD_COMPLETED_PENDING_CONFIRMATION)
                        .set(SFmHandleFileLogs::getStoragePath, tempFile.getPath())
                        .update();
                //！！！！！！！！！！通知人工校验
            } catch (IOException e) {
                log.error("报告上传失败！", e);
            }
        }
        return CommonResponse.success(remoteFileCfg.getHostPath() + tempFile.getName());
    }


    /**
     * 获取扫描配置
     *
     * @param handleEventDTO 对象
     * @return
     */
    @PostMapping("/getConfig")
    @SatPermission(apiDesc = "获取扫描配置")
    public CommonResponse<FileHandleCfg> getConfig(@RequestBody @Valid FileHandleEventDTO handleEventDTO) {
        RFmComputerUser fmComputerUser = ServiceUtil.instance.addComputerUser(ServiceUtil.instance.addComputer(handleEventDTO.getHostName()), handleEventDTO.getUserName());
        Long bigFileLength = Long.valueOf(customDictService.getValue(SfSuiteCustomDictLabelConstant.EVENT_BIG_FILE_LENGTH_CFG));
        return CommonResponse.success(new FileHandleCfg(bigFileLength, fmComputerUser.getLastScanTime()));
    }


    /**
     * 扫描完成，打标
     *
     * @param handleEventDTO 对象
     * @return
     */
    @PostMapping("/scanComplete")
    @SatPermission(apiDesc = "完成扫描")
    public CommonResponse<String> scanComplete(@RequestBody @Valid FileHandleEventDTO handleEventDTO) {
        RFmComputerUser fmComputerUser = ServiceUtil.instance.addComputerUser(ServiceUtil.instance.addComputer(handleEventDTO.getHostName()), handleEventDTO.getUserName());
        LocalDateTime now = LocalDateTime.now();
        fmComputerUser.setLastScanTime(now);
        fmComputerUserService.lambdaUpdate().eq(RFmComputerUser::getId, fmComputerUser.getId()).set(RFmComputerUser::getLastScanTime, now).update();
        return CommonResponse.success();
    }


}
