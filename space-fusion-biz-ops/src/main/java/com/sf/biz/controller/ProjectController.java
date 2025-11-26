package com.sf.biz.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.project.ProjectCreateDTO;
import com.sf.biz.model.dto.project.ProjectDeleteRequestDTO;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.dto.project.ProjectUpdateDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * 项目相关接口
 *
 * @author Wh
 * @since 2025-09-22
 */
@Slf4j
@RestController
@RequestMapping("/project")
@SatPermission(apiDesc = "项目相关接口")
@RequiredArgsConstructor
public class ProjectController {

    private final IBProjectsService projectsService;

    private final IDCustomDictService customDictService;


    private final List<String> PLAN_ACCESS_SUFFIX = StrUtil.split("jpg|jpeg|png|gif|bmp|pdf|txt|doc|docx|xls|xlsx|ppt|pptx|csv", "|");

    private final List<String> ACCESS_IMPORT_SUFFIX = StrUtil.split("xls|xlsx", "|");


    /**
     * 文件远程上传
     *
     * @param file
     * @return
     */
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传")
    public CommonResponse<String> addFile(
            @RequestParam Long planId,
            @RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if (!PLAN_ACCESS_SUFFIX.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展: " + prefix);
        }
        long currId = StpUtil.getLoginIdAsLong();
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(customDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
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

    /**
     * 创建项目
     *
     * @param createDTO 项目创建信息
     * @return 操作结果
     */
    @PostMapping("/create")
    @SatPermission(apiDesc = "创建项目")
    public CommonResponse<Long> createProject(@RequestBody @Valid ProjectCreateDTO createDTO) {
        log.info("开始创建项目，项目名称: {}, 项目编号: {}", createDTO.getProjectName(), createDTO.getProjectNumber());
        projectsService.createProject(createDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }

    /**
     * 更新项目
     *
     * @param updateDTO 项目更新信息
     * @return 操作结果
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新项目")
    public CommonResponse<Boolean> updateProject(@RequestBody @Valid ProjectUpdateDTO updateDTO) {
        log.info("开始更新项目，项目ID: {}, 项目名称: {}", updateDTO.getId(), updateDTO.getProjectName());
        projectsService.updateProject(updateDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }

    /**
     * 分页查询项目列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @PostMapping("/pageQuery")
    @SatPermission(apiDesc = "分页查询项目列表")
    public CommonResponse<Page<ProjectPageVO>> pageQuery(@RequestBody @Valid ProjectPageQueryDTO queryDTO) {
        log.info("开始分页查询项目列表，查询条件: {}", queryDTO);
        return CommonResponse.success(projectsService.listPage(queryDTO));
    }


    /**
     * 删除项目
     *
     * @param removeProcessDTO 项目删除请求
     * @return 操作结果
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除项目")
    public CommonResponse<Boolean> deleteProject(@RequestBody @Valid RemoveProcessDTO removeProcessDTO) {
        log.info("开始删除项目，项目ID: {}", removeProcessDTO.getDataId());
        projectsService.deleteProject(removeProcessDTO, SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }


    /**
     * 项目下拉列表（计划）
     */
    @SatPermission(apiDesc = "项目下拉列表（计划）")
    @PostMapping("/getPlanSelect")
    public CommonResponse<List<VueSelectVO>> getPlanSelect(@RequestParam(required = false) boolean local) {
      return CommonResponse.success(projectsService.lambdaQuery()
                .eq(BProjects::isFromSync, !local).list().stream().map(item->VueSelectVO.makeVo(item.getProjectNumber(), item.getId()))
              .toList() );

    }

}
