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
import com.sf.biz.model.entity.RProjectsAttachment;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.DataVersionEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.model.enums.ProjectTypeEnum;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.model.vo.ProjectVO;
import com.sf.biz.service.IBDataVersionService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IRDataProcessService;
import com.sf.biz.service.IRProjectsAttachmentService;
import com.sf.biz.service.IRProjectsTaskSourceService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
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

    @Autowired
    private IRProjectsTaskSourceService taskSourceService;

    @Autowired
    private IRProjectsAttachmentService attachmentService;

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
        fillDerivedFields(project, true);
        project.resetRequestId();
        project.resetVersion();

        // 保存项目
        this.save(project);

        // 保存任务来源、附件明细子表
        saveSubTables(project.getId(), project.getProjectNumber(),
                createDTO.getTaskSourceList(), createDTO.getAttachmentList());

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(null, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);
        dataVersionService.save(BDataVersion.createVersionEty(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project, currentUser));
        //发起审批
/*        dataProcessService.generateCallBack(DataProcessTypeEnum.PROJECT, OperationTypeEnum.UPDATE
                , currentUser, project.getId(), project.getRequestId(), project, project.getDiffJsonData()
                , getCardData(project), createDTO.getNodeVos());*/
        log.info("成功创建项目，项目ID: {}, 项目名称: {}", project.getId(), project.getProjectName());
    }


    public Map<String, String> getCardData(BProjects data) {
        Map<String, String> cardData = new HashMap<>();
        cardData.put("project_name", data.getProjectName());
        cardData.put("project_number", data.getProjectNumber());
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
        fillDerivedFields(project, false);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());

        project.resetRequestId();
        project.resetVersion();

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(existingProject, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);

        dataVersionService.save(BDataVersion.updateVersionEty(project.getVersionId(), project.getRequestId(), DataVersionEnum.PROJECT_INFO,
                project.getId(), project,diffJsonData, currentUser));

        updateById(project);

        // 覆盖保存任务来源、附件明细子表
        saveSubTables(project.getId(), project.getProjectNumber(),
                updateDTO.getTaskSourceList(), updateDTO.getAttachmentList());

        //发起审批
/*        dataProcessService.generateCallBack(DataProcessTypeEnum.PROJECT, OperationTypeEnum.UPDATE
                , currentUser, project.getId(), project.getRequestId(), project, project.getDiffJsonData()
                , getCardData(project), updateDTO.getNodeVos());*/

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyDevelopmentToEstablished(Long projectId, LoginUserInfo currentUser) {
        log.info("开始开拓转立项申请，项目ID: {}", projectId);

        BProjects existingProject = validProcess(projectId);
        if (DeleteFlagEnum.REMOVE.equals(existingProject.getDelFlag())) {
            throw new InvalidParamException("项目已删除，不可申请转立项：" + projectId);
        }
        if (!ProjectTypeEnum.DEVELOPMENT.equals(existingProject.getProjectType())) {
            String currentType = Objects.isNull(existingProject.getProjectType())
                    ? "未设置" : existingProject.getProjectType().getLabel();
            throw new InvalidParamException("仅开拓项目可申请转立项，当前项目类型：" + currentType);
        }

        // 当前未接入新审批流：提交即完成转换，项目类型由开拓项目变更为立项项目
        BProjects project = BeanUtil.copyProperties(existingProject, BProjects.class);
        project.setProjectType(ProjectTypeEnum.ESTABLISHED);
        project.setUpdatedAt(LocalDateTime.now());
        project.setUpdatedBy(currentUser.getUserId());

        project.resetRequestId();
        project.resetVersion();

        DiffJsonData diffJsonData = ServiceUtil.getDiffObjData(existingProject, project);
        project.getDiffJsonData().put(project.getId(), diffJsonData);

        dataVersionService.save(BDataVersion.updateVersionEty(project.getVersionId(), project.getRequestId(),
                DataVersionEnum.PROJECT_INFO, project.getId(), project, diffJsonData, currentUser));

        updateById(project);

        log.info("开拓转立项完成，项目ID: {}, 项目编号: {}", project.getId(), project.getProjectNumber());
    }

    @Override
    public Page<ProjectPageVO> listPage(ProjectPageQueryDTO queryDTO) {
        Page<ProjectPageVO> page = projectsMapper.listPage(queryDTO);
        if (CollectionUtil.isNotEmpty(page.getRecords())) {
            Set<Long> projectIds = page.getRecords().stream()
                    .map(ProjectPageVO::getId)
                    .collect(Collectors.toSet());
            Map<Long, List<String>> sourceMap = taskSourceService.getSourceMap(projectIds);
            Map<Long, UserBasicInfoVo> userMap = getUserMap();
            page.getRecords().forEach(vo -> {
                vo.setTaskSourceList(sourceMap.getOrDefault(vo.getId(), Collections.emptyList()));
                UserBasicInfoVo leader = userMap.get(vo.getProjectLeaderId());
                if (Objects.nonNull(leader)) {
                    vo.setProjectLeaderName(leader.getNickname());
                }
            });
        }
        return page;
    }

    @Override
    public ProjectVO getDetail(Long projectId) {
        BProjects project = this.getById(projectId);
        if (Objects.isNull(project) || DeleteFlagEnum.REMOVE.equals(project.getDelFlag())) {
            throw new InvalidParamException("ID不存在" + projectId);
        }
        ProjectVO vo = BeanUtil.copyProperties(project, ProjectVO.class);

        // 任务来源（子表，多值）
        vo.setTaskSourceList(taskSourceService.getSourceMap(Collections.singleton(projectId))
                .getOrDefault(projectId, Collections.emptyList()));

        // 附件明细（子表，多文件）
        List<RProjectsAttachment> attachments = attachmentService.getAttachmentMap(Collections.singleton(projectId))
                .getOrDefault(projectId, Collections.emptyList());
        vo.setAttachmentList(attachments.stream()
                .map(item -> new ProjectVO.AttachmentVO(item.getId(), item.getFileName(),
                        item.getFileUrl(), item.getFileSize()))
                .collect(Collectors.toList()));

        // 人员姓名回填
        Map<Long, UserBasicInfoVo> userMap = getUserMap();
        if (CollectionUtil.isNotEmpty(userMap)) {
            UserBasicInfoVo leader = userMap.get(project.getProjectLeaderId());
            if (Objects.nonNull(leader)) {
                vo.setProjectLeaderName(leader.getNickname());
            }
            UserBasicInfoVo creator = userMap.get(project.getCreatedBy());
            if (Objects.nonNull(creator)) {
                vo.setCreatedByName(creator.getNickname());
            }
            UserBasicInfoVo updater = userMap.get(project.getUpdatedBy());
            if (Objects.nonNull(updater)) {
                vo.setUpdatedByName(updater.getNickname());
            }
        }
        return vo;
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
        /*dataProcessService.generateCallBack(
                DataProcessTypeEnum.REVENUE_SCHEME,
                OperationTypeEnum.DELETE,
                currentUser,
                project.getId(),
                project.getRequestId(),
                project,
                project.getDiffJsonData(),
                getCardData(project),
                removeProcessDTO.getNodeVos()
        );*/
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
//        dataProcessService.validProcess(cacheData.getRequestId());
        return cacheData;
    }

    /**
     * 系统计算字段回填（需求 §4.4.3 #1 / #13 / #16 / #18）
     * <ul>
     *     <li>#1 日期：默认当天，可改（仅新增时补默认值）</li>
     *     <li>#13 预留费用 = 经费概算 − 预计总成本；计算值与修正值均落库留痕</li>
     *     <li>#16 时长（天）= 研制结束 − 研制开始（自然日含首尾）；计算值与修正值均落库留痕</li>
     *     <li>#18 项目启动时间：默认取研制开始时间，可改（仅新增时补默认值）</li>
     * </ul>
     *
     * @param project  待保存实体
     * @param isCreate 是否新增
     */
    private void fillDerivedFields(BProjects project, boolean isCreate) {
        if (isCreate && Objects.isNull(project.getCreationDate())) {
            project.setCreationDate(LocalDate.now());
        }

        // #14 / #15 研制开始须 ≤ 研制结束；#16 时长自动计算
        if (Objects.nonNull(project.getDevStartDate()) && Objects.nonNull(project.getDevEndDate())) {
            if (project.getDevEndDate().isBefore(project.getDevStartDate())) {
                throw new InvalidParamException("研制结束时间不能早于研制开始时间");
            }
            // 自然日间隔含首尾两天
            int calcDays = (int) (ChronoUnit.DAYS.between(project.getDevStartDate(), project.getDevEndDate()) + 1);
            project.setDevDurationDaysCalc(calcDays);
            if (Objects.isNull(project.getDevDurationDays())) {
                project.setDevDurationDays(calcDays);
            } else if (calcDays != project.getDevDurationDays()) {
                log.info("项目[{}]时长（天）人工修正：系统计算值={}天，修正后生效值={}天",
                        project.getProjectNumber(), calcDays, project.getDevDurationDays());
            }
        }

        // #18 项目启动时间默认取研制开始时间
        if (isCreate && Objects.isNull(project.getStartTime()) && Objects.nonNull(project.getDevStartDate())) {
            project.setStartTime(project.getDevStartDate());
        }

        // #13 预留费用自动计算
        if (Objects.nonNull(project.getBudgetEstimate()) && Objects.nonNull(project.getEstimatedTotalCost())) {
            BigDecimal calcReserved = project.getBudgetEstimate().subtract(project.getEstimatedTotalCost());
            project.setReservedCostCalc(calcReserved);
            if (Objects.isNull(project.getReservedCost())) {
                project.setReservedCost(calcReserved);
            } else if (calcReserved.compareTo(project.getReservedCost()) != 0) {
                log.info("项目[{}]预留费用（万元）人工修正：系统计算值={}，修正后生效值={}",
                        project.getProjectNumber(), calcReserved, project.getReservedCost());
            }
        }
    }

    /**
     * 覆盖保存项目子表：任务来源（#7 多值）、附件明细（#22 多文件）
     */
    private void saveSubTables(Long projectId, String projectNumber, List<String> taskSourceList,
                               List<ProjectCreateDTO.AttachmentDTO> attachmentList) {
        if (Objects.isNull(projectId)) {
            return;
        }
        if (Objects.nonNull(taskSourceList)) {
            taskSourceService.replaceByProjectId(projectId, taskSourceList);
        }
        if (Objects.nonNull(attachmentList)) {
            List<RProjectsAttachment> entities = attachmentList.stream()
                    .filter(Objects::nonNull)
                    .map(item -> new RProjectsAttachment()
                            .setFileName(item.getFileName())
                            .setFileUrl(item.getFileUrl())
                            .setFileSize(item.getFileSize()))
                    .collect(Collectors.toList());
            attachmentService.replaceByProjectId(projectId, projectNumber, entities);
        }
    }

    /**
     * 获取人员基础信息，失败时降级为空集合（不影响项目详情主数据返回）
     */
    private Map<Long, UserBasicInfoVo> getUserMap() {
        try {
            Map<Long, UserBasicInfoVo> infoMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
            return Objects.isNull(infoMap) ? Collections.emptyMap() : infoMap;
        } catch (Exception e) {
            log.warn("获取人员基础信息失败，详情页人员姓名降级处理", e);
            return Collections.emptyMap();
        }
    }
}
