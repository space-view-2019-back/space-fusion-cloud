package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ProjectCreateDTO;
import com.sf.biz.model.dto.ProjectDeleteRequestDTO;
import com.sf.biz.model.dto.ProjectDetailRequestDTO;
import com.sf.biz.model.dto.ProjectPageQueryDTO;
import com.sf.biz.model.dto.ProjectUpdateDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.model.vo.ProjectVO;
import com.sf.biz.service.IBProjectsService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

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
        
        try {
            // 获取当前登录用户ID
            Long loginUserId = SpaceFusionStpUtil.getLoginId();
            
            // 创建项目
            Long projectId = projectsService.createProject(createDTO, loginUserId);
            
            log.info("成功创建项目，项目ID: {}, 项目名称: {}", projectId, createDTO.getProjectName());
            return CommonResponse.success(projectId);
            
        } catch (Exception e) {
            log.error("创建项目失败，项目名称: {}", createDTO.getProjectName(), e);
            return CommonResponse.error("创建项目失败：" + e.getMessage());
        }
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
        
        try {
            // 获取当前登录用户ID
            Long loginUserId = SpaceFusionStpUtil.getLoginId();
            
            // 更新项目
            Boolean result = projectsService.updateProject(updateDTO, loginUserId);
            
            if (result) {
                log.info("成功更新项目，项目ID: {}, 项目名称: {}", updateDTO.getId(), updateDTO.getProjectName());
            } else {
                log.error("更新项目失败，项目ID: {}", updateDTO.getId());
            }
            
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("更新项目失败，项目ID: {}", updateDTO.getId(), e);
            return CommonResponse.error("更新项目失败：" + e.getMessage());
        }
    }

    /**
     * 获取项目详情
     *
     * @param requestDTO 项目详情查询请求
     * @return 项目详情
     */
    @PostMapping("/detail")
    @SatPermission(apiDesc = "获取项目详情")
    public CommonResponse<ProjectVO> getProjectDetail(@RequestBody @Valid ProjectDetailRequestDTO requestDTO) {
        log.info("开始获取项目详情，项目ID: {}", requestDTO.getProjectId());
        
        try {
            // 获取项目详情
            ProjectVO projectVO = projectsService.getProjectDetail(requestDTO.getProjectId());
            
            log.info("成功获取项目详情，项目ID: {}, 项目名称: {}", requestDTO.getProjectId(), projectVO.getProjectName());
            return CommonResponse.success(projectVO);
            
        } catch (Exception e) {
            log.error("获取项目详情失败，项目ID: {}", requestDTO.getProjectId(), e);
            return CommonResponse.error("获取项目详情失败：" + e.getMessage());
        }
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
        
        try {
            // 分页查询项目列表
            Page<ProjectPageVO> result = projectsService.pageQuery(queryDTO);
            
            log.info("分页查询成功，总记录数: {}, 当前页: {}, 每页大小: {}",
                    result.getTotal(), result.getCurrent(), result.getSize());
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("分页查询项目列表失败", e);
            return CommonResponse.error("分页查询失败：" + e.getMessage());
        }
    }


    /**
     * 删除项目
     *
     * @param requestDTO 项目删除请求
     * @return 操作结果
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除项目")
    public CommonResponse<Boolean> deleteProject(@RequestBody @Valid ProjectDeleteRequestDTO requestDTO) {
        log.info("开始删除项目，项目ID: {}", requestDTO.getProjectId());
        
        try {
            // 获取当前登录用户ID
            Long loginUserId = SpaceFusionStpUtil.getLoginId();
            
            // 删除项目
            Boolean result = projectsService.deleteProject(requestDTO.getProjectId(), loginUserId);
            
            if (result) {
                log.info("成功删除项目，项目ID: {}", requestDTO.getProjectId());
            } else {
                log.error("删除项目失败，项目ID: {}", requestDTO.getProjectId());
            }
            
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("删除项目失败，项目ID: {}", requestDTO.getProjectId(), e);
            return CommonResponse.error("删除项目失败：" + e.getMessage());
        }
    }
}
