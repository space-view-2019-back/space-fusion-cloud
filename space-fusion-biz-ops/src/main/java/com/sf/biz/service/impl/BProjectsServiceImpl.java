package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BProjectsMapper;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.project.ProjectCreateDTO;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.dto.project.ProjectUpdateDTO;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.service.IBDataVersionService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IRDataProcessService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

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


    @Autowired
    private IRDataProcessService dataProcessService;

    @Autowired
    private IBDataVersionService dataVersionService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private BProjectsMapper projectsMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createProject(ProjectCreateDTO createDTO, LoginUserInfo currentUser) {
        log.info("开始创建项目，项目名称: {}, 项目编号: {}", createDTO.getProjectName(), createDTO.getProjectNumber());
        // 检查项目编号是否已存在
        LambdaQueryWrapper<BProjects> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BProjects::getProjectNumber, createDTO.getProjectNumber()).    eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL);
        if (this.count(queryWrapper) > 0) {
            throw new InvalidParamException("项目编号已存在：" + createDTO.getProjectNumber());
        }
        // 构建项目实体
        BProjects project = BeanUtil.copyProperties(createDTO, BProjects.class);
        project.resetRequestId();
        project.resetVersion();

        // 保存项目
        this.save(project);

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(null, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);
        dataVersionService.save(BDataVersion.createVersionEty(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project, currentUser));
        //发起审批
        dataProcessService.generateCallBack(DataProcessTypeEnum.PROJECT, OperationTypeEnum.UPDATE
                , currentUser, project.getId(), project.getRequestId(), project, project.getDiffJsonData()
                , getCardData(project), createDTO.getNodeVos());
        log.info("成功创建项目，项目ID: {}, 项目名称: {}", project.getId(), project.getProjectName());
    }


    public Map<String, String> getCardData(BProjects data) {
        Map<String, String> cardData = new HashMap<>();
        cardData.put("project_name", data.getProjectName());
        cardData.put("project_number", data.getProjectNumber());
//        cardData.put("customer_name", data.getCustomerName());
//        cardData.put("project_category", data.getProjectCategory());
        cardData.put("project_leader", spaceFusionBasicFeignService.getBasicInfoAll().getInfo().get(data.getProjectLeaderId()).getNickname());
        return cardData;
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProject(ProjectUpdateDTO updateDTO,  LoginUserInfo currentUser) {
        log.info("开始更新项目，项目ID: {}, 项目名称: {}", updateDTO.getId(), updateDTO.getProjectName());
        
        // 检查项目是否存在
        BProjects existingProject = validProcess(updateDTO.getId());

        // 检查项目编号是否被其他项目使用
        if (!existingProject.getProjectNumber().equals(updateDTO.getProjectNumber())) {
            LambdaQueryWrapper<BProjects> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper
                    .eq(BProjects::getProjectNumber, updateDTO.getProjectNumber())
                    .eq(BProjects::getDelFlag, DeleteFlagEnum.NORMAL)
                    .ne(BProjects::getId, updateDTO.getId());
            if (this.count(queryWrapper) > 0) {
               throw new InvalidParamException("项目编号已存在：" + updateDTO.getProjectNumber());
            }
        }
        
        // 更新项目信息
        BProjects project = BeanUtil.copyProperties(updateDTO, BProjects.class);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());

        project.resetRequestId();
        project.resetVersion();

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(existingProject, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);

        dataVersionService.save(BDataVersion.updateVersionEty(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project,diffJsonData, currentUser));

        updateById(project);
        //发起审批
        dataProcessService.generateCallBack(DataProcessTypeEnum.PROJECT, OperationTypeEnum.UPDATE
                , currentUser, project.getId(), project.getRequestId(), project, project.getDiffJsonData()
                , getCardData(project), updateDTO.getNodeVos());

    }
    @Override
    public Page<ProjectPageVO> listPage(ProjectPageQueryDTO queryDTO) {
        return projectsMapper.listPage(queryDTO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProject(RemoveProcessDTO removeProcessDTO, LoginUserInfo currentUser) {
        log.info("开始删除项目，项目ID: {}", removeProcessDTO.getDataId());
        
        // 检查项目是否存在
        BProjects project = validProcess(removeProcessDTO.getDataId());

        project.resetVersion();
        project.setDelFlag(DeleteFlagEnum.REMOVE);
        project.getDiffJsonData().put(project.getId(), DiffJsonData.makeDelete());

        updateById(project);

        dataVersionService.save(BDataVersion.removeVersionEntity(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project, currentUser));

        // 5. 审批流回调（按需，如果有的话），类似 create
        dataProcessService.generateCallBack(
                DataProcessTypeEnum.REVENUE_SCHEME,
                OperationTypeEnum.DELETE,
                currentUser,
                project.getId(),
                project.getRequestId(),
                project,
                project.getDiffJsonData(),
                getCardData(project),
                removeProcessDTO.getNodeVos()
        );
    }

    @Override
    public Map<Long, String> getProjects(Boolean isAll, Set<Long> projectIds) {
       return lambdaQuery().select(BProjects::getId,BProjects::getProjectNumber)
               .in(CollectionUtil.isNotEmpty(projectIds), BProjects::getId, projectIds)
                .eq(!isAll,BProjects::getDelFlag,DeleteFlagEnum.NORMAL)
                .orderByDesc(BProjects::getProjectNumber).list().stream().collect(Collectors.toMap(BProjects::getId, BProjects::getProjectNumber));

    }

    public BProjects validProcess(Long dataId) {
        BProjects cacheData = this.getById(dataId);
        if (Objects.isNull(cacheData)) {
            throw new InvalidParamException("ID不存在" + dataId);
        }
        dataProcessService.validProcess(cacheData.getRequestId());
        return cacheData;
    }
}
