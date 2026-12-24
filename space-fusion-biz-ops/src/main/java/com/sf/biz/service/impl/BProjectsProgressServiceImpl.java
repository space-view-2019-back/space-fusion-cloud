package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BProjectsProgressMapper;
import com.sf.biz.model.dto.project.ProjectProgressReportDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.BProjectsProgress;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.vo.project.ProjectProgressVO;
import com.sf.biz.service.IBProjectsProgressService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目进展填报 服务实现类
 * </p>
 * <p>每次填报追加一条记录，历史记录不覆盖；填报人仅限项目负责人，项目须处于「推进中」状态。
 * </p>
 *
 * @author Wh
 * @since 2026-12-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProjectsProgressServiceImpl
        extends ServiceImpl<BProjectsProgressMapper, BProjectsProgress>
        implements IBProjectsProgressService {

    private final IBProjectsService projectsService;

    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long reportProgress(ProjectProgressReportDTO reportDTO, LoginUserInfo currentUser) {
        BProjects project = projectsService.getById(reportDTO.getProjectId());
        if (ObjectUtil.isNull(project) || DeleteFlagEnum.REMOVE.equals(project.getDelFlag())) {
            throw new InvalidParamException("项目不存在：" + reportDTO.getProjectId());
        }
        if (!ProjectStatusEnum.IN_PROGRESS.equals(project.getProjectStatus())) {
            throw new InvalidParamException("仅推进中的项目可填报进展");
        }
        if (ObjectUtil.isNull(currentUser) || !Objects.equals(project.getProjectLeaderId(), currentUser.getUserId())) {
            throw new InvalidParamException("仅项目负责人可填报进展");
        }

        BProjectsProgress progress = new BProjectsProgress()
                .setProjectId(project.getId())
                .setProjectNumber(project.getProjectNumber())
                .setCurrentProgress(reportDTO.getCurrentProgress().trim())
                .setNextPlan(reportDTO.getNextPlan().trim());
        progress.pushCreatedInfo(currentUser.getUserId());

        save(progress);
        log.info("填报项目进展，项目ID: {}, 项目代号: {}, 记录ID: {}",
                project.getId(), project.getProjectNumber(), progress.getId());
        return progress.getId();
    }

    /**
     * 查询项目的手工填报进展记录
     * <p>只查「进展填报表」（{@code b_projects_progress}），不含导入的周进展；
     * 与导入数据的合并由
     * {@link com.sf.biz.service.impl.ProjectProgressTimelineServiceImpl} 负责。</p>
     */
    @Override
    public List<ProjectProgressVO> listByProjectId(Long projectId) {
        if (ObjectUtil.isNull(projectId)) {
            return Collections.emptyList();
        }
        List<BProjectsProgress> records = lambdaQuery()
                .eq(BProjectsProgress::getProjectId, projectId)
                .eq(BProjectsProgress::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BProjectsProgress::getCreatedAt)
                .list();
        if (CollectionUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        List<ProjectProgressVO> voList = records.stream()
                .map(this::transVO)
                .collect(Collectors.toList());
        fillReporterName(voList);
        return voList;
    }

    /**
     * 批量查询多个项目的手工填报进展记录
     * <p>不回填填报人姓名：列表页只需要进展内容与时间。</p>
     */
    @Override
    public List<ProjectProgressVO> listByProjectIds(List<Long> projectIds) {
        if (CollectionUtil.isEmpty(projectIds)) {
            return Collections.emptyList();
        }
        List<BProjectsProgress> records = lambdaQuery()
                .in(BProjectsProgress::getProjectId, projectIds)
                .eq(BProjectsProgress::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BProjectsProgress::getCreatedAt)
                .list();
        if (CollectionUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        return records.stream()
                .map(this::transVO)
                .collect(Collectors.toList());
    }

    /**
     * 实体转VO
     */
    private ProjectProgressVO transVO(BProjectsProgress progress) {
        return ProjectProgressVO.builder()
                .id(progress.getId())
                .projectId(progress.getProjectId())
                .projectNumber(progress.getProjectNumber())
                .currentProgress(progress.getCurrentProgress())
                .nextPlan(progress.getNextPlan())
                .createdAt(progress.getCreatedAt())
                .createdBy(progress.getCreatedBy())
                .build();
    }

    /**
     * 回填填报人姓名，失败时降级为空
     */
    private void fillReporterName(List<ProjectProgressVO> voList) {
        try {
            Map<Long, UserBasicInfoVo> userMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
            if (ObjectUtil.isNull(userMap)) {
                return;
            }
            voList.forEach(item -> {
                UserBasicInfoVo user = userMap.get(item.getCreatedBy());
                if (ObjectUtil.isNotNull(user)) {
                    item.setCreatedByName(user.getNickname());
                }
            });
        } catch (Exception e) {
            log.warn("获取人员基础信息失败，填报人姓名降级处理", e);
        }
    }
}
