package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.dao.mapper.BProjectsMapper;
import com.sf.biz.model.dto.ProjectCreateDTO;
import com.sf.biz.model.dto.ProjectPageQueryDTO;
import com.sf.biz.model.dto.ProjectUpdateDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.model.vo.ProjectVO;
import com.sf.biz.service.IBProjectsService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 项目信息主表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProjectsServiceImpl extends ServiceImpl<BProjectsMapper, BProjects> implements IBProjectsService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProject(ProjectCreateDTO createDTO, Long loginUserId) {
        log.info("开始创建项目，项目名称: {}, 项目编号: {}", createDTO.getProjectName(), createDTO.getProjectNumber());
        
        // 检查项目编号是否已存在
        LambdaQueryWrapper<BProjects> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BProjects::getProjectNumber, createDTO.getProjectNumber());
        if (this.count(queryWrapper) > 0) {
            throw new RuntimeException("项目编号已存在：" + createDTO.getProjectNumber());
        }
        
        // 构建项目实体
        BProjects project = BProjects.builder()
                .projectName(createDTO.getProjectName())
                .projectAbbreviation(createDTO.getProjectAbbreviation())
                .projectNumber(createDTO.getProjectNumber())
                .creatorUserId(createDTO.getCreatorUserId())
                .creationDate(createDTO.getCreationDate())
                .projectAttributes(createDTO.getProjectAttributes())
                .fundingSource(createDTO.getFundingSource())
                .customerName(createDTO.getCustomerName())
                .establishmentBasis(createDTO.getEstablishmentBasis())
                .projectLeaderId(createDTO.getProjectLeaderId())
                .developmentCycle(createDTO.getDevelopmentCycle())
                .deliverables(createDTO.getDeliverables())
                .startTime(createDTO.getStartTime())
                .projectCategory(createDTO.getProjectCategory())
                .projectBackground(createDTO.getProjectBackground())
                .otherNotes(createDTO.getOtherNotes())
                .createdAt(LocalDateTime.now())
                .createdBy(loginUserId)
                .updatedAt(LocalDateTime.now())
                .updatedBy(loginUserId)
                .build();
        
        // 保存项目
        this.save(project);
        
        log.info("成功创建项目，项目ID: {}, 项目名称: {}", project.getId(), project.getProjectName());
        return project.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateProject(ProjectUpdateDTO updateDTO, Long loginUserId) {
        log.info("开始更新项目，项目ID: {}, 项目名称: {}", updateDTO.getId(), updateDTO.getProjectName());
        
        // 检查项目是否存在
        BProjects existingProject = this.getById(updateDTO.getId());
        if (existingProject == null) {
            throw new RuntimeException("项目不存在，ID：" + updateDTO.getId());
        }
        
        // 检查项目编号是否被其他项目使用
        if (!existingProject.getProjectNumber().equals(updateDTO.getProjectNumber())) {
            LambdaQueryWrapper<BProjects> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(BProjects::getProjectNumber, updateDTO.getProjectNumber())
                    .ne(BProjects::getId, updateDTO.getId());
            if (this.count(queryWrapper) > 0) {
                throw new RuntimeException("项目编号已存在：" + updateDTO.getProjectNumber());
            }
        }
        
        // 更新项目信息
        BProjects project = BeanUtil.copyProperties(updateDTO, BProjects.class);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(loginUserId);
        
        boolean result = this.updateById(project);
        
        if (result) {
            log.info("成功更新项目，项目ID: {}, 项目名称: {}", project.getId(), project.getProjectName());
        } else {
            log.error("更新项目失败，项目ID: {}", updateDTO.getId());
        }
        
        return result;
    }

    @Override
    public ProjectVO getProjectDetail(Long projectId) {
        log.info("开始获取项目详情，项目ID: {}", projectId);
        
        BProjects project = this.getById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在，ID：" + projectId);
        }
        
        // 转换为VO（这里简化处理，实际项目中可能需要查询用户信息等）
        ProjectVO projectVO = BeanUtil.copyProperties(project, ProjectVO.class);
        
        log.info("成功获取项目详情，项目ID: {}, 项目名称: {}", projectId, project.getProjectName());
        return projectVO;
    }

    @Override
    public Page<ProjectPageVO> pageQuery(ProjectPageQueryDTO queryDTO) {
        log.info("开始分页查询项目列表，查询条件: {}", queryDTO);
        
        // 参数验证和默认值设置
        if (queryDTO.getPageNum() == null || queryDTO.getPageNum() < 1) {
            queryDTO.setPageNum(1);
        }
        if (queryDTO.getPageSize() == null || queryDTO.getPageSize() < 1) {
            queryDTO.setPageSize(10);
        }
        if (StrUtil.isBlank(queryDTO.getOrderBy())) {
            queryDTO.setOrderBy("updatedAt");
        }
        if (StrUtil.isBlank(queryDTO.getOrderDirection())) {
            queryDTO.setOrderDirection("desc");
        }
        
        // 构建查询条件
        LambdaQueryWrapper<BProjects> queryWrapper = new LambdaQueryWrapper<>();
        
        if (StrUtil.isNotBlank(queryDTO.getProjectName())) {
            queryWrapper.like(BProjects::getProjectName, queryDTO.getProjectName());
        }
        if (StrUtil.isNotBlank(queryDTO.getProjectNumber())) {
            queryWrapper.like(BProjects::getProjectNumber, queryDTO.getProjectNumber());
        }
        if (StrUtil.isNotBlank(queryDTO.getProjectCategory())) {
            queryWrapper.eq(BProjects::getProjectCategory, queryDTO.getProjectCategory());
        }
        if (queryDTO.getProjectLeaderId() != null) {
            queryWrapper.eq(BProjects::getProjectLeaderId, queryDTO.getProjectLeaderId());
        }
        if (StrUtil.isNotBlank(queryDTO.getCustomerName())) {
            queryWrapper.like(BProjects::getCustomerName, queryDTO.getCustomerName());
        }
        if (StrUtil.isNotBlank(queryDTO.getFundingSource())) {
            queryWrapper.eq(BProjects::getFundingSource, queryDTO.getFundingSource());
        }
        if (queryDTO.getCreationDateStart() != null) {
            queryWrapper.ge(BProjects::getCreationDate, queryDTO.getCreationDateStart());
        }
        if (queryDTO.getCreationDateEnd() != null) {
            queryWrapper.le(BProjects::getCreationDate, queryDTO.getCreationDateEnd());
        }
        if (queryDTO.getStartTimeStart() != null) {
            queryWrapper.ge(BProjects::getStartTime, queryDTO.getStartTimeStart());
        }
        if (queryDTO.getStartTimeEnd() != null) {
            queryWrapper.le(BProjects::getStartTime, queryDTO.getStartTimeEnd());
        }
        
        // 排序
        switch (queryDTO.getOrderBy()) {
            case "projectName":
                if ("asc".equals(queryDTO.getOrderDirection())) {
                    queryWrapper.orderByAsc(BProjects::getProjectName);
                } else {
                    queryWrapper.orderByDesc(BProjects::getProjectName);
                }
                break;
            case "startTime":
                if ("asc".equals(queryDTO.getOrderDirection())) {
                    queryWrapper.orderByAsc(BProjects::getStartTime);
                } else {
                    queryWrapper.orderByDesc(BProjects::getStartTime);
                }
                break;
            case "createdAt":
                if ("asc".equals(queryDTO.getOrderDirection())) {
                    queryWrapper.orderByAsc(BProjects::getCreatedAt);
                } else {
                    queryWrapper.orderByDesc(BProjects::getCreatedAt);
                }
                break;
            default:
                if ("asc".equals(queryDTO.getOrderDirection())) {
                    queryWrapper.orderByAsc(BProjects::getUpdatedAt);
                } else {
                    queryWrapper.orderByDesc(BProjects::getUpdatedAt);
                }
                break;
        }
        
        // 创建分页对象
        Page<BProjects> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        
        // 执行分页查询
        Page<BProjects> projectPage = this.page(page, queryWrapper);
        
        // 转换为VO
        Page<ProjectPageVO> result = new Page<>(projectPage.getCurrent(), projectPage.getSize(), projectPage.getTotal());
        List<ProjectPageVO> projectPageVOList = projectPage.getRecords().stream()
                .map(project -> {
                    ProjectPageVO vo = BeanUtil.copyProperties(project, ProjectPageVO.class);
                    // 这里可以添加用户名称查询逻辑
                    return vo;
                })
                .toList();
        result.setRecords(projectPageVOList);
        
        log.info("分页查询完成，总记录数: {}, 当前页: {}, 每页大小: {}", 
                result.getTotal(), result.getCurrent(), result.getSize());
        
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteProject(Long projectId, Long loginUserId) {
        log.info("开始删除项目，项目ID: {}", projectId);
        
        // 检查项目是否存在
        BProjects project = this.getById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在，ID：" + projectId);
        }
        
        // 删除项目
        boolean result = this.removeById(projectId);
        
        if (result) {
            log.info("成功删除项目，项目ID: {}, 项目名称: {}", projectId, project.getProjectName());
        } else {
            log.error("删除项目失败，项目ID: {}", projectId);
        }
        
        return result;
    }
}
