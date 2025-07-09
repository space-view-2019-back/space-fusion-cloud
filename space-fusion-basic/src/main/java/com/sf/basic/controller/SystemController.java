package com.sf.basic.controller;


import cn.hutool.core.bean.BeanUtil;
import com.sf.basic.model.dto.sys.SystemLogsDTO;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.vo.system.SystemVo;
import com.sf.basic.service.IBSystemService;
import com.sf.basic.service.IDSysDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;


/**
 * 系统配置接口
 */
@Slf4j
@RestController
@RequestMapping("system")
@SatPermission(apiDesc = "系统配置", satellite = false)
public class SystemController {

    @Autowired
    private IBSystemService systemService;

    @Autowired
    private IDSysDictService sysDictService;

    /**
     * 获取授权系统列表
     *
     * @return
     */
    @SatPermission(apiDesc = "获取授权系统列表", satellite = false)
    @GetMapping("/assignList")
    public CommonResponse<List<SystemVo>> assignList() {
        return CommonResponse.success(systemService.assignList(SpaceFusionStpUtil.getLoginInfo().getSystems(),Boolean.FALSE));
    }

    /**
     * 获取系统选择列表
     *
     * @return
     */
    @SatPermission(apiDesc = "获取系统选择列表", satellite = false,type = ApiTypeEnum.PUBLIC_API)
    @GetMapping("/selectList")
    public CommonResponse<List<SystemVo>> selectList() {
        return CommonResponse.success(systemService.assignList(SpaceFusionStpUtil.getLoginInfo().getSystems(),true));
    }

    /**
     * 获取系统更新日志
     *
     * @return
     */
    @SatPermission(apiDesc = "获取系统日志", satellite = false)
    @GetMapping("/logs")
    public CommonResponse<String> logs() {
        return CommonResponse.success(FileUtil.readString(getLogsFile(), StandardCharsets.UTF_8));
    }

    /**
     * 更新系统日志
     *
     * @return
     */
    @SatPermission(apiDesc = "更新系统日志", satellite = false)
    @PostMapping("/logsUpdate")
    public CommonResponse<String> logsUpdate(@Valid @RequestBody SystemLogsDTO logsDTO) {
        File logsFile = getLogsFile();
        FileUtil.writeString(logsDTO.getLogData(),logsFile, StandardCharsets.UTF_8);
        return CommonResponse.success();
    }

    private File getLogsFile(){
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(sysDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        return new File( remoteFileCfg.getStoragePath()+"system_logs.txt");

    }

    @SatPermission(apiDesc = "获取当前平台应用配置", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @GetMapping("/platformAppConfig")
    public CommonResponse<SystemApiVo> platformAppConfig(@RequestParam(name = "sysCode") String sysCode) {
        BSystem system = systemService.lambdaQuery().eq(BSystem::getSysCode, sysCode).one();
        if (system == null) {
            return CommonResponse.errorMsg("当前平台应用不存在");
        }
        SystemApiVo systemApiVo = new SystemApiVo();
        BeanUtil.copyProperties(system, systemApiVo);
        return CommonResponse.success(systemApiVo);
    }


}