package com.sf.basic.controller;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.basic.model.dto.sys.MaintenanceSystemDTO;
import com.sf.basic.model.dto.sys.SaveSystemInfoDTO;
import com.sf.basic.model.dto.sys.SystemLogsDTO;
import com.sf.basic.model.dto.sys.SystemSortChangeDTO;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.enums.SystemStatusEnum;
import com.sf.basic.model.vo.system.SystemVo;
import com.sf.basic.service.IBSystemService;
import com.sf.basic.service.IBTeamService;
import com.sf.basic.service.IDSysDictService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;


/**
 * 系统配置接口
 */
@Slf4j
@RestController
@RequestMapping("/system")
@SatPermission(apiDesc = "系统配置")
public class SystemController {

    @Autowired
    private IBSystemService systemService;

    @Autowired
    private IBTeamService teamService;

    @Autowired
    private IDSysDictService sysDictService;

    /**
     * 获取当前用户已授权的系统列表。
     * 这个列表通常用于展示在主导航或仪表盘，让用户可以切换到他们有权访问的系统。
     *
     * @return CommonResponse<List<SystemVo>> 包含系统视图对象列表的通用响应体。
     */
    @SatPermission(apiDesc = "获取授权系统列表", type = ApiTypeEnum.PUBLIC_API)
    @GetMapping("/assignList")
    public CommonResponse<List<SystemVo>> assignList() {
        // 1. 获取当前登录用户的信息。
        // 2. 从登录信息中提取该用户有权访问的系统ID列表。
        // 3. 调用 systemService 的 assignList 方法，查询这些系统的详细信息。
        // 4. `Boolean.FALSE` 可能表示不查询所有系统，只查询授权的。
        return CommonResponse.success(systemService.assignList(SpaceFusionStpUtil.getLoginInfo().getCommonSystemSet(),  Boolean.FALSE));
    }

    /**
     * 获取用于下拉选择框的系统列表。
     * 这个接口通常用于表单中，如“请选择一个关联系统”，返回的列表可能包含所有可用的系统，而不仅限于当前用户授权的。
     *
     * @return CommonResponse<List<SystemVo>> 包含系统视图对象列表的通用响应体。
     */
    @SatPermission(apiDesc = "获取系统选择列表", type = ApiTypeEnum.PUBLIC_API)
    @GetMapping("/selectList")
    public CommonResponse<List<SystemVo>> selectList() {
        // 1. 获取当前登录用户的信息。
        // 2. 调用 systemService 的 assignList 方法。
        // 3. `true` 可能表示查询所有系统，用于选择列表。
        return CommonResponse.success(systemService.assignList(SpaceFusionStpUtil.getLoginInfo().getCommonSystemSet(), Boolean.TRUE));
    }

    /**
     * 获取管理员的系统列表。
     * @return CommonResponse<List<SystemVo>> 包含系统视图对象列表的通用响应体。
     */
    @SatPermission(apiDesc = "获取管理员的系统列表", type = ApiTypeEnum.PUBLIC_API)
    @GetMapping("/adminList")
    public CommonResponse<List<SystemVo>> adminList() {
        // 1. 获取当前登录用户的信息。
        // 2. 调用 systemService 的 assignList 方法。
        // 3. `true` 可能表示查询所有系统，用于选择列表。
        return CommonResponse.success(systemService.adminList(SpaceFusionStpUtil.getLoginInfo().getAdminSystemSet()));
    }

    /**
     * 获取系统的更新日志内容。
     * 日志内容通常存储在一个文本文件中，此方法读取该文件并以字符串形式返回。
     *
     * @return CommonResponse<String> 包含日志文件内容的通用响应体。
     */
    @SatPermission(apiDesc = "获取系统日志")
    @GetMapping("/logs")
    public CommonResponse<String> logs() {
        // 1. 调用 getLogsFile() 方法获取日志文件的File对象。
        // 2. 使用 FileUtil 工具类读取文件内容，指定编码为UTF-8以避免乱码。
        // 3. 将读取到的字符串内容包装在成功响应中返回。
        return CommonResponse.success(FileUtil.readString(getLogsFile(), StandardCharsets.UTF_8));
    }

    /**
     * 更新并保存系统日志。
     * 接收前端传来的新日志内容，并将其覆盖写入到日志文件中。
     *
     * @param logsDTO 包含新日志内容的数据传输对象（DTO）。
     * @return CommonResponse<String> 操作成功的通用响应体。
     */
    @SatPermission(apiDesc = "更新系统日志")
    @PostMapping("/logsUpdate")
    public CommonResponse<String> logsUpdate(@Valid @RequestBody SystemLogsDTO logsDTO) {
        // 1. 获取日志文件的File对象。
        // 2. 从DTO中获取新的日志数据。
        // 3. 使用 FileUtil 将新数据写入文件，指定UTF-8编码，并覆盖原有内容。
        File logsFile = getLogsFile();
        FileUtil.writeString(logsDTO.getLogData(), logsFile, StandardCharsets.UTF_8);
        return CommonResponse.success();
    }

    /**
     * [私有辅助方法] 获取系统日志文件的File对象。
     * 该方法封装了获取日志文件路径的逻辑，路径配置存储在系统字典中。
     *
     * @return File 日志文件的File对象。
     */
    private File getLogsFile() {
        // 1. 从系统字典服务中，根据键名 `REMOTE_FILE_CFG` 获取文件配置的JSON字符串。
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(sysDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        // 2. 解析JSON字符串为 RemoteFileCfg 对象。
        // 3. 拼接存储路径和固定的日志文件名 "system_logs.txt"，创建并返回File对象。
        return new File(remoteFileCfg.getStoragePath() + "system_logs.txt");
    }

    /**
     * 保存或更新系统信息。
     * 这是一个通用的保存接口，根据传入的DTO中是否包含ID来判断是新增还是更新操作。
     *
     * @param systemInfoDTO 包含系统信息的DTO，经过@Valid注解校验。
     * @return CommonResponse<String> 操作成功的通用响应体。
     */
    @SatPermission(apiDesc = "保存系统信息")
    @PostMapping("/save")
    public CommonResponse<String> save(@RequestBody @Valid SaveSystemInfoDTO systemInfoDTO) {
        // 1. 将DTO转换为数据库实体对象 BSystem。
        BSystem system = systemInfoDTO.transEty();
        // 2. 判断DTO中是否存在ID。
        if (ObjectUtil.isNotNull(systemInfoDTO.getId())) {
            // 如果ID不为空，则为更新操作。
            // 这里逻辑似乎有误：查询缓存并判断是否存在，如果存在则返回错误。这通常用于防止重复创建，但在更新场景下不合理。
            // 可能是想检查ID是否存在于数据库中，如果不存在则无法更新。
            BSystem cacheSystem = systemService.getById(systemInfoDTO.getId());
            if (ObjectUtil.isNull(cacheSystem)) { // 修正逻辑：如果根据ID找不到记录，则报错
                return CommonResponse.errorMsg("要更新的系统不存在，ID：" + systemInfoDTO.getId());
            }
        } else {
            system.setId(IdUtil.getSnowflakeNextId());
            // 如果ID为空，则为新增操作。
            // 为新系统创建一个默认的顶级团队(Team)。
            BTeam team = new BTeam(system.getId(), system.getName(), MenuUtil.DEF_PARENT_ID, SfCoreSystemGlobalConstant.TOP_LEVEL);
            team.setSystemId(system.getId()); // 关联团队与系统
            team.setGroupId(system.getId());
            teamService.save(team);
        }
        // 3. 调用 mybatis-plus 的 saveOrUpdate 方法，自动处理新增或更新。
        systemService.saveOrUpdate(system);
        return CommonResponse.success();
    }

    /**
     * 将指定系统设置为维护状态。
     *
     * @param systemDTO 包含系统ID和预计维护结束时间的DTO。
     * @return CommonResponse<String> 操作成功的通用响应体。
     */
    @SatPermission(apiDesc = "系统维护")
    @PostMapping("/maintenance")
    public CommonResponse<String> maintenance(@RequestBody @Valid MaintenanceSystemDTO systemDTO) {
        // 1. 根据ID从数据库获取系统信息，检查系统是否存在。
        BSystem cacheSystem = systemService.getById(systemDTO.getId());
        // 2. 如果系统不存在 (cacheSystem为null)，则返回错误信息。
        if (ObjectUtil.isNull(cacheSystem)) { // 修正了判断逻辑
            return CommonResponse.errorMsg("指定的系统不存在，无法设置维护状态。");
        }
        // 3. 使用 LambdaUpdate 构建更新语句：
        systemService.lambdaUpdate()
                .eq(BSystem::getId, systemDTO.getId()) // WHERE id = ?
                .set(BSystem::getMaintenanceEndTime, systemDTO.getEndTime()) // SET maintenance_end_time = ?
                .set(BSystem::getStatus, SystemStatusEnum.MAINTENANCE) // SET status = 'MAINTENANCE'
                .update(); // 执行更新
        return CommonResponse.success();
    }

    /**
     * 结束指定系统的维护状态。
     * 将系统状态恢复为“运行中”，并清除维护结束时间。
     *
     * @param id 要结束维护的系统ID。
     * @return CommonResponse<String> 操作成功的通用响应体。
     */
    @SatPermission(apiDesc = "系统维护结束")
    @PostMapping("/maintenanceEnd")
    public CommonResponse<String> maintenanceEnd(@RequestParam Long id) {
        // 1. 使用 LambdaUpdate 构建更新语句：
        systemService.lambdaUpdate()
                .eq(BSystem::getId, id) // WHERE id = ?
                .set(BSystem::getMaintenanceEndTime, null) // SET maintenance_end_time = NULL
                .set(BSystem::getStatus, SystemStatusEnum.RUNNING) // SET status = 'RUNNING'
                .update(); // 执行更新
        return CommonResponse.success();
    }

    /**
     * 删除系统。
     *
     * @param id 要删除的系统ID。
     */
    @SatPermission(apiDesc = "删除系统")
    @PostMapping("/remove")
    public CommonResponse<String> remove(@RequestParam Long id) {
        systemService.removeById(id); // 执行更新
        return CommonResponse.success();
    }


    /**
     * 获取所有系统的列表。
     * 此接口返回系统中所有已配置的系统信息，通常用于管理后台的列表展示。
     *
     * @return CommonResponse<List<SystemApiVo>> 包含所有系统视图对象列表的通用响应体。
     */
    @SatPermission(apiDesc = "系统列表")
    @PostMapping("/list")
    public CommonResponse<List<BSystem>> list() {
        // 调用 systemService 的 queryAll 方法查询所有系统数据
        return CommonResponse.success(systemService.queryAll());
    }


    /**
     * 获取系统时间(秒)
     *
     * @return CommonResponse<List<SystemApiVo>> 包含所有系统视图对象列表的通用响应体。
     */
    @SatPermission(apiDesc = "系统时间(秒)",type =  ApiTypeEnum.OPEN_API  )
    @PostMapping("/secTime")
    public CommonResponse<Long> secTime() {
        return CommonResponse.success(DateUtil.getUnixSecTime(LocalDateTime.now()));
    }

    @SatPermission(apiDesc = "获取当前平台应用配置", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @GetMapping("/platformAppConfig")
    public CommonResponse<SystemApiVo> platformAppConfig(@RequestParam(name = "sysCode", required = false) String sysCode,
                                                         @RequestParam(name = "systemId", required = false) Long systemId) {
        // 必须传其中一个值
        if(StrUtil.isBlank(sysCode) && systemId == null){
            return CommonResponse.errorMsg("必须传其中一个值");
        }
        BSystem system;
        if (StrUtil.isNotBlank(sysCode)) {
            // 使用 sysCode 查询
            system = systemService.lambdaQuery().eq(BSystem::getSysCode, sysCode).one();
        } else {
            // 使用 systemId 查询
            system = systemService.lambdaQuery().eq(BSystem::getId, systemId).one();
        }
        if (system == null) {
            return CommonResponse.errorMsg("当前平台应用不存在");
        }
        SystemApiVo systemApiVo = new SystemApiVo();
        BeanUtil.copyProperties(system, systemApiVo);
        return CommonResponse.success(systemApiVo);
    }

}